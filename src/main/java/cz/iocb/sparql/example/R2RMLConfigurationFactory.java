package cz.iocb.sparql.example;

import static cz.iocb.sparql.engine.mapping.classes.BuiltinClasses.xsdString;
import java.lang.reflect.InvocationTargetException;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Hashtable;
import java.util.List;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.Name;
import javax.naming.NamingException;
import javax.naming.RefAddr;
import javax.naming.Reference;
import javax.naming.spi.ObjectFactory;
import javax.sql.DataSource;
import cz.iocb.sparql.engine.config.SparqlDatabaseConfiguration;
import cz.iocb.sparql.engine.database.DatabaseSchema;
import cz.iocb.sparql.engine.database.Table;
import cz.iocb.sparql.engine.database.TableColumn;
import cz.iocb.sparql.engine.mapping.ConstantIriMapping;
import cz.iocb.sparql.engine.mapping.JoinTableQuadMapping.JoinColumns;
import cz.iocb.sparql.engine.mapping.ParametrisedIriMapping;
import cz.iocb.sparql.engine.mapping.ParametrisedLiteralMapping;
import cz.iocb.sparql.engine.mapping.classes.EnumUserIriClass;
import cz.iocb.sparql.engine.mapping.classes.IntegerUserIriClass;
import cz.iocb.sparql.engine.mapping.classes.UserIriClass;
import cz.iocb.sparql.engine.parser.model.IRI;



public class R2RMLConfigurationFactory implements ObjectFactory
{
    @Override
    public Object getObjectInstance(Object obj, Name name, Context context, Hashtable<?, ?> environment)
            throws ClassNotFoundException, NoSuchMethodException, SecurityException, InstantiationException,
            IllegalAccessException, IllegalArgumentException, InvocationTargetException, NamingException
    {
        if(!(obj instanceof Reference))
            return null;

        Reference ref = (Reference) obj;
        RefAddr datasourceRef = ref.get("datasource");
        RefAddr serviceRef = ref.get("service");
        RefAddr sourceRef = ref.get("source");

        if(datasourceRef == null || sourceRef == null)
            return null;

        Context contextX = (Context) (new InitialContext()).lookup("java:comp/env");
        DataSource datasource = (DataSource) contextX.lookup((String) datasourceRef.getContent());
        String service = serviceRef == null ? null : (String) serviceRef.getContent();
        String source = (String) sourceRef.getContent();

        try
        {
            switch(source)
            {
                case "example1.ttl":
                    return getMappingForExample1(service, datasource);

                case "example2.ttl":
                    return getMappingForExample2(service, datasource);

                default:
                    return null;
            }
        }
        catch(SQLException e)
        {
            throw new InvocationTargetException(e);
        }
    }


    /*
    @prefix rr: <http://www.w3.org/ns/r2rml#>.
    @prefix ex: <http://example.com/ns#>.

    <#TriplesMap1>
        rr:logicalTable [ rr:tableName "example1.EMP" ];
        rr:subjectMap [
            rr:template "http://data.example.com/employee/{EMPNO}";
            rr:class ex:Employee;
        ];
        rr:predicateObjectMap [
            rr:predicate ex:name;
            rr:objectMap [ rr:column "ENAME" ];
        ];
        rr:predicateObjectMap [
            rr:predicate ex:department;
            rr:objectMap [
                rr:parentTriplesMap <#TriplesMap2>;
                rr:joinCondition [
                    rr:child "DEPTNO";
                    rr:parent "DEPTNO";
                ];
            ];
        ].

    <#TriplesMap2>
        rr:logicalTable [ rr:tableName "example1.DEPT" ];
        rr:subjectMap [
            rr:template "http://data.example.com/department/{DEPTNO}";
            rr:class ex:Department;
        ];
        rr:predicateObjectMap [
            rr:predicate ex:name;
            rr:objectMap [ rr:column "DNAME" ];
        ];
        rr:predicateObjectMap [
            rr:predicate ex:location;
            rr:objectMap [ rr:column "LOC" ];
        ].
     */
    private static SparqlDatabaseConfiguration getMappingForExample1(String service, DataSource datasource)
            throws SQLException
    {
        DatabaseSchema schema = new DatabaseSchema(datasource);

        SparqlDatabaseConfiguration config = new SparqlDatabaseConfiguration(service, datasource, schema, false);


        /* iri classes */

        UserIriClass employeeIriClass = new IntegerUserIriClass("iri:emp", "integer",
                "http://data.example.com/employee/");
        UserIriClass departmentIriClass = new IntegerUserIriClass("iri:dep", "integer",
                "http://data.example.com/department/");

        config.addIriClass(employeeIriClass);
        config.addIriClass(departmentIriClass);


        /* triple mappings */

        Table empTable = new Table("example1", "EMP");
        Table deptTable = new Table("example1", "DEPT");

        // <#TriplesMap1>

        {
            var subject = new ParametrisedIriMapping(employeeIriClass, List.of(new TableColumn("EMPNO")));
            var predicate = new ConstantIriMapping(new IRI("http://www.w3.org/1999/02/22-rdf-syntax-ns#type"));
            var object = new ConstantIriMapping(new IRI("http://example.com/ns#Employee"));
            config.addQuadMapping(empTable, null, subject, predicate, object);
        }

        {
            var subject = new ParametrisedIriMapping(employeeIriClass, List.of(new TableColumn("EMPNO")));
            var predicate = new ConstantIriMapping(new IRI("http://example.com/ns#name"));
            var object = new ParametrisedLiteralMapping(xsdString, List.of(new TableColumn("ENAME")));
            config.addQuadMapping(empTable, null, subject, predicate, object);
        }

        {
            var subject = new ParametrisedIriMapping(employeeIriClass, List.of(new TableColumn("EMPNO")));
            var predicate = new ConstantIriMapping(new IRI("http://example.com/ns#department"));
            var object = new ParametrisedIriMapping(departmentIriClass, List.of(new TableColumn("DEPTNO")));
            config.addQuadMapping(List.of(empTable, deptTable),
                    List.of(new JoinColumns(new TableColumn("DEPTNO"), new TableColumn("DEPTNO"))), null, subject,
                    predicate, object);
        }

        // <#TriplesMap2>

        {
            var subject = new ParametrisedIriMapping(departmentIriClass, List.of(new TableColumn("DEPTNO")));
            var predicate = new ConstantIriMapping(new IRI("http://www.w3.org/1999/02/22-rdf-syntax-ns#type"));
            var object = new ConstantIriMapping(new IRI("http://example.com/ns#Department"));
            config.addQuadMapping(deptTable, null, subject, predicate, object);
        }

        {
            var subject = new ParametrisedIriMapping(departmentIriClass, List.of(new TableColumn("DEPTNO")));
            var predicate = new ConstantIriMapping(new IRI("http://example.com/ns#name"));
            var object = new ParametrisedLiteralMapping(xsdString, List.of(new TableColumn("DNAME")));
            config.addQuadMapping(deptTable, null, subject, predicate, object);
        }

        {
            var subject = new ParametrisedIriMapping(departmentIriClass, List.of(new TableColumn("DEPTNO")));
            var predicate = new ConstantIriMapping(new IRI("http://example.com/ns#location"));
            var object = new ParametrisedLiteralMapping(xsdString, List.of(new TableColumn("LOC")));
            config.addQuadMapping(deptTable, null, subject, predicate, object);
        }

        return config;
    }


    /*
    @prefix rr: <http://www.w3.org/ns/r2rml#>.
    @prefix ex: <http://example.com/ns#>.

    <#TriplesMap1>
        rr:logicalTable [ rr:tableName "EMP" ];
        rr:subjectMap [
            rr:template "http://data.example.com/employee/{EMPNO}";
            rr:class ex:Employee;
        ];
        rr:predicateObjectMap [
            rr:predicate ex:name;
            rr:objectMap [ rr:column "ENAME" ];
        ].

    <#TriplesMap2>
        rr:logicalTable [ rr:tableName "DEPT" ];
        rr:subjectMap [
            rr:template "http://data.example.com/department/{DEPTNO}";
            rr:class ex:Department;
        ];
        rr:predicateObjectMap [
            rr:predicate ex:name;
            rr:objectMap [ rr:column "DNAME" ];
        ];
        rr:predicateObjectMap [
            rr:predicate ex:location;
            rr:objectMap [ rr:column "LOC" ];
        ].

    <#TriplesMap3>
        rr:logicalTable [ rr:tableName "EMP2DEPT" ];
        rr:subjectMap [
            rr:template "http://data.example.com/employee/{EMPNO}";
        ];
        rr:predicateObjectMap [
          rr:predicate ex:department;
          rr:objectMap [ rr:template "http://data.example.com/department/{DEPTNO}" ];
        ].

    <#TriplesMap4>
        rr:logicalTable [ rr:sqlQuery """

            SELECT EMP.*, (CASE JOB
                WHEN 'CLERK' THEN 'general-office'
                WHEN 'NIGHTGUARD' THEN 'security'
                WHEN 'ENGINEER' THEN 'engineering'
            END) ROLE FROM EMP

            """ ];
        rr:subjectMap [
            rr:template "http://data.example.com/employee/{EMPNO}";
        ];
        rr:predicateObjectMap [
            rr:predicate ex:role;
            rr:objectMap [ rr:template "http://data.example.com/roles/{ROLE}" ];
        ].
     */
    private static SparqlDatabaseConfiguration getMappingForExample2(String service, DataSource datasource)
            throws SQLException
    {
        DatabaseSchema schema = new DatabaseSchema(datasource);

        SparqlDatabaseConfiguration config = new SparqlDatabaseConfiguration(service, datasource, schema, false);


        /* iri classes */

        UserIriClass employeeIriClass = new IntegerUserIriClass("iri:emp", "integer",
                "http://data.example.com/employee/");
        UserIriClass departmentIriClass = new IntegerUserIriClass("iri:dep", "integer",
                "http://data.example.com/department/");

        HashMap<IRI, String> roles = new HashMap<IRI, String>();
        roles.put(new IRI("http://data.example.com/roles/general-office"), "CLERK");
        roles.put(new IRI("http://data.example.com/roles/security"), "NIGHTGUARD");
        roles.put(new IRI("http://data.example.com/roles/engineering"), "ENGINEER");
        UserIriClass roleIriClass = new EnumUserIriClass("iri:role", "varchar", roles);

        config.addIriClass(employeeIriClass);
        config.addIriClass(departmentIriClass);
        config.addIriClass(roleIriClass);


        /* triple mappings */

        Table empTable = new Table("example2", "EMP");
        Table deptTable = new Table("example2", "DEPT");
        Table emp2deptTable = new Table("example2", "EMP2DEPT");

        // <#TriplesMap1>

        {
            var subject = new ParametrisedIriMapping(employeeIriClass, List.of(new TableColumn("EMPNO")));
            var predicate = new ConstantIriMapping(new IRI("http://www.w3.org/1999/02/22-rdf-syntax-ns#type"));
            var object = new ConstantIriMapping(new IRI("http://example.com/ns#Employee"));
            config.addQuadMapping(empTable, null, subject, predicate, object);
        }

        {
            var subject = new ParametrisedIriMapping(employeeIriClass, List.of(new TableColumn("EMPNO")));
            var predicate = new ConstantIriMapping(new IRI("http://example.com/ns#name"));
            var object = new ParametrisedLiteralMapping(xsdString, List.of(new TableColumn("ENAME")));
            config.addQuadMapping(empTable, null, subject, predicate, object);
        }

        // <#TriplesMap2>

        {
            var subject = new ParametrisedIriMapping(departmentIriClass, List.of(new TableColumn("DEPTNO")));
            var predicate = new ConstantIriMapping(new IRI("http://www.w3.org/1999/02/22-rdf-syntax-ns#type"));
            var object = new ConstantIriMapping(new IRI("http://example.com/ns#Department"));
            config.addQuadMapping(deptTable, null, subject, predicate, object);
        }

        {
            var subject = new ParametrisedIriMapping(departmentIriClass, List.of(new TableColumn("DEPTNO")));
            var predicate = new ConstantIriMapping(new IRI("http://example.com/ns#name"));
            var object = new ParametrisedLiteralMapping(xsdString, List.of(new TableColumn("DNAME")));
            config.addQuadMapping(deptTable, null, subject, predicate, object);
        }

        {
            var subject = new ParametrisedIriMapping(departmentIriClass, List.of(new TableColumn("DEPTNO")));
            var predicate = new ConstantIriMapping(new IRI("http://example.com/ns#location"));
            var object = new ParametrisedLiteralMapping(xsdString, List.of(new TableColumn("LOC")));
            config.addQuadMapping(deptTable, null, subject, predicate, object);
        }

        // <#TriplesMap3>

        {
            var subject = new ParametrisedIriMapping(employeeIriClass, List.of(new TableColumn("EMPNO")));
            var predicate = new ConstantIriMapping(new IRI("http://example.com/ns#department"));
            var object = new ParametrisedIriMapping(departmentIriClass, List.of(new TableColumn("DEPTNO")));
            config.addQuadMapping(emp2deptTable, null, subject, predicate, object);
        }

        // <#TriplesMap4>

        {
            var subject = new ParametrisedIriMapping(employeeIriClass, List.of(new TableColumn("EMPNO")));
            var predicate = new ConstantIriMapping(new IRI("http://example.com/ns#role"));
            var object = new ParametrisedIriMapping(roleIriClass, List.of(new TableColumn("JOB")));
            config.addQuadMapping(empTable, null, subject, predicate, object);
        }

        return config;
    }
}
