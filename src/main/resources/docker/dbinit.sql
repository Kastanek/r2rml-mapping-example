create schema uuid;
create schema pgcrypto;
create schema sparql;

create extension "uuid-ossp" with schema uuid;
create extension "pgcrypto" with schema pgcrypto;
create extension "pgsparql";


create schema "example1";

create table "example1"."DEPT"
(
  "DEPTNO" INTEGER PRIMARY KEY,
  "DNAME"  VARCHAR(30),
  "LOC"    VARCHAR(100)
);

create table "example1"."EMP"
(
  "EMPNO"  INTEGER PRIMARY KEY,
  "ENAME"  VARCHAR(100),
  "JOB"    VARCHAR(20),
  "DEPTNO" INTEGER REFERENCES "example1"."DEPT"("DEPTNO")
);

insert into "example1"."DEPT" values (10, 'APPSERVER', 'NEW YORK');
insert into "example1"."EMP" values (7369, 'SMITH', 'CLERK', 10);


create schema "example2";

create table "example2"."EMP"
(
  "EMPNO"  INTEGER PRIMARY KEY,
  "ENAME"  VARCHAR(100),
  "JOB"    VARCHAR(20)
);

create table "example2"."DEPT"
(
  "DEPTNO" INTEGER PRIMARY KEY,
  "DNAME"  VARCHAR(30),
  "LOC"    VARCHAR(100)
);

create table "example2"."EMP2DEPT"
(
  "EMPNO"  INTEGER REFERENCES "example2"."EMP"("EMPNO"),
  "DEPTNO" INTEGER REFERENCES "example2"."DEPT"("DEPTNO"),
  PRIMARY KEY ("EMPNO", "DEPTNO")
);

insert into "example2"."EMP" values (7369, 'SMITH', 'CLERK');
insert into "example2"."EMP" values (7370, 'SMITH', 'NIGHTGUARD');
insert into "example2"."EMP" values (7400, 'JONES', 'ENGINEER');

insert into "example2"."DEPT" values (10, 'APPSERVER', 'NEW YORK');
insert into "example2"."DEPT" values (20, 'RESEARCH', 'BOSTON');

insert into "example2"."EMP2DEPT" values (7369, 10);
insert into "example2"."EMP2DEPT" values (7370, 20);
insert into "example2"."EMP2DEPT" values (7400, 10);
