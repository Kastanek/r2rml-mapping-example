package cz.iocb.sparql.example;

import static org.junit.jupiter.api.Assertions.assertTrue;
import java.io.InputStream;
import java.nio.file.Paths;
import org.apache.jena.datatypes.TypeMapper;
import org.apache.jena.graph.Node;
import org.apache.jena.graph.NodeFactory;
import org.apache.jena.riot.Lang;
import org.apache.jena.riot.RDFDataMgr;
import org.apache.jena.riot.RDFFormat;
import org.apache.jena.riot.RDFParser;
import org.apache.jena.sparql.core.DatasetGraph;
import org.apache.jena.sparql.core.DatasetGraphFactory;
import org.apache.jena.sparql.core.Quad;
import org.apache.jena.sparql.util.IsoMatcher;
import org.apache.tomcat.jdbc.pool.DataSource;
import org.apache.tomcat.jdbc.pool.PoolProperties;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.images.builder.ImageFromDockerfile;
import org.testcontainers.utility.DockerImageName;
import cz.iocb.sparql.engine.config.SparqlDatabaseConfiguration;
import cz.iocb.sparql.engine.rdf.BlankNode;
import cz.iocb.sparql.engine.rdf.Iri;
import cz.iocb.sparql.engine.rdf.LangStringLiteral;
import cz.iocb.sparql.engine.rdf.RdfTerm;
import cz.iocb.sparql.engine.rdf.TypedLiteral;
import cz.iocb.sparql.engine.request.Engine;
import cz.iocb.sparql.engine.request.Request;
import cz.iocb.sparql.engine.request.Result;
import cz.iocb.sparql.mapping.r2rml.R2RMLLoader;


/**
 * Loads each example mapping against the example database and compares the whole dataset it generates with the
 * expected one in {@code src/test/resources/expected}.
 */
class ExamplesIT
{
    private static PostgreSQLContainer<?> container;
    private static DataSource datasource;


    @BeforeAll
    @SuppressWarnings("resource")
    static void startDatabase()
    {
        String imageName = new ImageFromDockerfile("sparql-example")
                .withFileFromPath(".", Paths.get("src/main/resources/docker")).get();
        container = new PostgreSQLContainer<>(DockerImageName.parse(imageName).asCompatibleSubstituteFor("postgres"));
        container.start();

        PoolProperties p = new PoolProperties();
        p.setUrl(container.getJdbcUrl());
        p.setUsername(container.getUsername());
        p.setPassword(container.getPassword());
        p.setDriverClassName(org.postgresql.Driver.class.getCanonicalName());
        datasource = new DataSource(p);
    }


    @AfterAll
    static void stopDatabase()
    {
        datasource.close();
        container.stop();
    }


    @ParameterizedTest
    @CsvSource(nullValues = "-", value = {
            "example1, -",
            "example2, -",
            "example3, http://data.example.com/book/"
    })
    void exampleGeneratesTheExpectedDataset(String example, String base) throws Exception
    {
        SparqlDatabaseConfiguration config;

        try(InputStream mapping = resource(example + ".ttl"))
        {
            R2RMLLoader loader = new R2RMLLoader();
            config = base == null ? loader.load(null, datasource, mapping) : loader.load(null, datasource, mapping, base);
        }

        DatasetGraph expected = DatasetGraphFactory.create();
        RDFParser.source(resource("expected/" + example + ".nq")).lang(Lang.NQUADS).parse(expected);

        DatasetGraph actual = materialize(config);

        assertTrue(IsoMatcher.isomorphic(expected, actual), () -> "generated dataset:\n" + nquads(actual));
    }


    private static DatasetGraph materialize(SparqlDatabaseConfiguration config) throws Exception
    {
        DatasetGraph dataset = DatasetGraphFactory.create();

        try(Request request = new Engine(config).getRequest())
        {
            try(Result result = request.execute("SELECT ?s ?p ?o WHERE { ?s ?p ?o }"))
            {
                while(result.next())
                    dataset.add(Quad.defaultGraphIRI, node(result.getRow()[0]), node(result.getRow()[1]),
                            node(result.getRow()[2]));
            }

            try(Result result = request.execute("SELECT ?g ?s ?p ?o WHERE { GRAPH ?g { ?s ?p ?o } }"))
            {
                while(result.next())
                    dataset.add(node(result.getRow()[0]), node(result.getRow()[1]), node(result.getRow()[2]),
                            node(result.getRow()[3]));
            }
        }

        return dataset;
    }


    private static Node node(RdfTerm term)
    {
        return switch(term)
        {
            case Iri iri -> NodeFactory.createURI(iri.getValue());
            case BlankNode blankNode -> NodeFactory.createBlankNode(blankNode.getLabel());
            case LangStringLiteral literal -> NodeFactory.createLiteralLang(literal.getValue(), literal.getTag());
            case TypedLiteral literal -> NodeFactory.createLiteralDT(literal.getValue(),
                    TypeMapper.getInstance().getSafeTypeByName(literal.getType().getValue()));
            default -> throw new IllegalArgumentException("unexpected term " + term);
        };
    }


    private static String nquads(DatasetGraph dataset)
    {
        java.io.StringWriter out = new java.io.StringWriter();
        RDFDataMgr.write(out, dataset, RDFFormat.NQUADS);
        return out.toString();
    }


    private static InputStream resource(String name)
    {
        return ExamplesIT.class.getClassLoader().getResourceAsStream(name);
    }
}
