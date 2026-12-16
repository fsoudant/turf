select eloEntraineur, course_dateCourse from participation join course on 
						participation.course_dateCourse =course.dateCourse AND 
						participation.course_rc = course.rc 
						where entraineur_uid=1640476605003 
						and course.dateCourse<1651363200000 
						and course.typecourse_uid=4
						and (course.typeschevaux&4)>0 
						order by course_dateCourse desc limit 1;

					
select * from participation join course on
						participation.course_dateCourse =course.dateCourse AND 
						participation.course_rc = course.rc 
						where course.courue =1 and course.dateCourse < 1378512000000
						and participation.eloCheval is null
						order by course_dateCourse;
					
select * from participation where course_dateCourse <1692489600000	and place is not null and (eloCheval is null	 || elOJockey is null);

					
select count(*) from course where nbParticipants <2;
					
update participation set gainCheval=null, gainEntraineur=null, gainJockey=NULL ,eloCheval=null, eloEntraineur=null, eloJockey=null ;


select distinct course_dateCourse  from participation where entraineur_uid in (select uid from entraineur where nom = "Small");
select count(*) from participation where jockey_uid in (select uid from jockey where nom = "Small");

select course.*, hippodrome.nom from course, hippodrome on course.hippodrome_uid = hippodrome.uid where ageMin=0 and ageMax=6;


select count(*), ageMin, ageMax from course group by ageMin, ageMax 

select * from participation where cheval_uid=1650151721686

delete from participation where cheval_uid=1650151721686


select * from hippodrome where uid=1641250675976

select * from jockey where code like '%pp-robinson%';
select * from jockey where id like '%4325%';


select * from cheval where nom like 'tonic'

select * from cheval where id is null

select * from entraineur where nom like '%Strassmeier%' order by nom

select distinct elocheval from participation order by elocheval asc

select distinct elojockey from participation order by elojockey asc

select distinct dotation from course order by dotation asc

SELECT * from participation where  cheval_uid=1641241841071;

select * from participation where eloCheval is null and order by course_dateCourse

select * from course where typeschevaux is null or typeschevaux =0

select cheval.nom, participation.* from participation, cheval where cheval.uid = participation.cheval_uid  order by gainCheval desc limit 5;


select course_dateCourse, gainEntraineur from participation where entraineur_uid=1640475721986 order by course_dateCourse 

select course.* from course where course.courue=1 and (select sum (participation.place) from participation
						where participation.course_hippodrome_uid = course.hippodrome_uid AND 
						participation.course_dateCourse =course.dateCourse AND 
						participation.course_numero = course.numero 
						group by 
						participation.course_hippodrome_uid , participation.course_dateCourse , participation.course_numero) is null;
					
					
select * from course where typeCourse_uid=2 and typesChevaux=7 and ageMin>=3 and ageMax<=3 and dateCourse<1663200000000 and nbParticipants=17 order by dateCourse desc

select * from course where courue=1 and ageMax=null


select course.* from course where courue=1 and ageMin>=5 and ageMax<=5 and typeCourse_uid=4 and typesChevaux=3  and dateCourse<1705190400000 and nbParticipants>=12 order by nbParticipants asc, dateCourse desc limit 3000

select * from cheval where annee is null order by nom

select  count(*) ,nbparticipants, typecourse_uid  from course group by nbParticipants, typecourse_uid  order by course.nbParticipants desc


select * from participation, course where jockey_uid  is null and participation.course_numero =course.numero and participation.course_dateCourse = course.dateCourse and participation.course_hippodrome_uid =course.hippodrome_uid and course.courue =1 ;
select * from participation, course where entraineur_uid  is null and participation.course_numero =course.numero and participation.course_dateCourse = course.dateCourse and participation.course_hippodrome_uid =course.hippodrome_uid and course.courue =1 ;
select course.dateCourse, hippodrome.nom , course.numero ,participation.* from participation, course , hippodrome where entraineur_uid  is null and jockey_uid is null and participation.course_numero =course.numero and participation.course_dateCourse = course.dateCourse and participation.course_hippodrome_uid =course.hippodrome_uid and course.courue =1 order by dateCourse asc;

select hippodrome.nom, cheval.nom, course.dateCourse , participation.* from participation join course on 
						participation.course_hippodrome_uid = course.hippodrome_uid AND 
						participation.course_dateCourse =course.dateCourse AND 
						participation.course_numero = course.numero 
						join hippodrome on
						participation.course_hippodrome_uid = hippodrome.uid 
						join cheval on
						participation.cheval_uid =cheval.uid 
						where entraineur_uid is null 
						and jockey_uid is null
						and course.courue =1
						order by course_dateCourse asc;
					
					select hippodrome.nom, cheval.nom, course.dateCourse , participation.* from participation join course on 
						participation.course_hippodrome_uid = course.hippodrome_uid AND 
						participation.course_dateCourse =course.dateCourse AND 
						participation.course_numero = course.numero 
						join hippodrome on
						participation.course_hippodrome_uid = hippodrome.uid 
						join cheval on
						participation.cheval_uid =cheval.uid 
						where participation.numero is null 
						and course.courue =1
						order by course_dateCourse asc;
					
select distinct cheval.* from cheval , participation where cheval.uid not in (select distinct participation.cheval_uid  from participation);
select Entraineur.* from Entraineur , participation where Entraineur.uid not in (select distinct participation.entraineur_uid  from participation);
select jockey.* from jockey , participation where jockey.uid not in (select distinct participation.jockey_uid  from participation);

update  participation  set entraineur_uid= null where entraineur_uid in (select uid from entraineur where nom is null) 

delete from jockey where nom is null 


select * from entraineur where code like '_a%'

select COUNT(*) from jockey;

select distinct participation.* from participation, cheval where participation.cheval_uid not in (select uid from cheval);




update jockey set id = ' '|| id || ' ' where id not like '% ';

delete from participation where numero=0;

SELECT   COUNT(*) AS nbr_doublon, participation.course_hippodrome_uid ,participation.course_dateCourse , participation.course_numero , participation.numero 
FROM     participation
GROUP BY participation.course_hippodrome_uid ,participation.course_dateCourse , participation.course_numero , participation.numero 
HAVING   COUNT(*) > 1;

select * from jockey where id like " % % %";

select count(*) , code from jockey group by code having count(*)>1;

select * from cheval where code like '% cd %'


select course.dateCourse ,hippodrome.nom ,course.numero , participation.numero  from participation 
				join course on 
					participation.course_hippodrome_uid = course.hippodrome_uid AND 
					participation.course_dateCourse =course.dateCourse AND 
					participation.course_numero = course.numero 
				join hippodrome on
					participation.course_hippodrome_uid=hippodrome.uid
						where participation.cheval_uid in 
							(select uid from cheval where cheval.id=" oups ");
						
SELECT   entraineur.id,entraineur.nom
FROM     entraineur
where id is not null
GROUP BY entraineur.id 
HAVING   COUNT(*) > 1;

select * from cheval where code like "%finaliste%";

select count(*), code  from entraineur group by code having count(*) >1 order by count(*) desc ;
select count(*), id  from jockey group by id having count(*) >1;
select * from jockey where id like "% 4049 %";
update participation set entraineur_uid=1641031046873 where entraineur_uid=1640540797585;

select count(*), code  from cheval group by code having count(*) >1;
select * from cheval where code=" abaton ";

select * from entraineur where id is NULL;
select count(*) from entraineur;

select count(*), entraineur_uid from participation where jockey_uid =1707170331407 group by entraineur_uid ;
select * from entraineur where uid in (select  entraineur_uid from participation where jockey_uid =1707170331407 group by entraineur_uid);
select count(course_hippodrome_uid), course_hippodrome_uid   from participation where entraineur_uid =1712639130364 group by course_hippodrome_uid  ;
select count(cheval_uid), cheval_uid   from participation where jockey_uid =1640472464150 group by cheval_uid  order by count(cheval_uid) desc;



select * from entraineur where id like '0%' or id like '1%' or id like '2%' or id like '3%' or id like '4%' or id like '5%' or id like '6%' or id like '7%' or id like '8%' or id like '9%';
select * from entraineur where code like '% b-marie %' order by code;
select * from entraineur where id like '% 2898 %' ;

select * from entraineur where uid=1707247630941;
select * from jockey where uid =0;



select * from entraineur where nom like 'blandin';
select * from cheval     where nom like '%King%' order by nom;



select * from entraineur     where code like '% al-m-zarooni %';
select * from entraineur     where id   like '% 4637 %';
select * from entraineur     where uid  in(  1728684308195,1728683454548 );
select * from cheval         where code like '% provence %';
select * from cheval         where code like '% c-chassagne %';
select * from jockey         where code like '% c-chassagne %' ;
select * from jockey         where id   like '% 9709 %' ;
select * from jockey         where nom   like '%C. Maujean%' ;
select * from jockey         where uid   = 1707171533085;


select * from participation where entraineur_uid = 1728684284161 order by course_dateCourse asc;
UPDATE participation SET entraineur_uid = 1728747712664 WHERE entraineur_uid = 1728683450451;
DELETE FROM Entraineur WHERE uid=1728683450451;



select * from jockey where id like '% 3373 %';

SELECT j.* FROM jockey j LEFT JOIN participation p ON j.uid = p.jockey_uid WHERE p.jockey_uid IS NULL;
SELECT j.* FROM jockey j WHERE NOT EXISTS (SELECT 1 FROM participation p WHERE j.uid = p.jockey_uid);

delete FROM jockey WHERE NOT EXISTS (SELECT 1 FROM participation p WHERE jockey.uid = p.jockey_uid);

SELECT e.* FROM entraineur e WHERE NOT EXISTS (SELECT 1 FROM participation p WHERE e.uid = p.entraineur_uid);

// cette requete permet de réaliser un no like;

SELECT *  FROM entraineur  WHERE NOT EXISTS (SELECT 1 FROM entraineur p WHERE entraineur.uid=p.uid AND (p.id is null or p.id like '% '));^-
SELECT * FROM jockey  WHERE NOT EXISTS (SELECT 1 FROM jockey p WHERE jockey.uid=p.uid and (p.id is null or p.id like '% '));







select course_rc ,numero,place,eloCheval ,eloEntraineur ,eloJockey ,gainCheval,gainEntraineur ,gainJockey  
from participation where version=1 order by course_dateCourse , course_rc ,numero;

select * from entraineur where id not in (select uid from entraineur where id like '% ');

select count(*) as doublon, course.* from course group by hippodrome_uid,dateCourse,numero having count(*) >1;
select count(*) as doublon, participation.* from participation group by course_hippodrome_uid,course_dateCourse,course_numero,numero having count(*) >1;

select participation.*, hippodrome.nom from participation,hippodrome where hippodrome.uid=course_hippodrome_uid and course_hippodrome_uid=1640385434164 and course_dateCourse=1182038400000 and course_numero=2 ;

select hippodrome_uid,count(hippodrome_uid) from course join participation on participation.course_dateCourse =course.dateCourse AND participation.course_rc = course.rc where participation.Cheval_uid=1729792075692 group by hippodrome_uid;
SELECT * FROM participation WHERE participation.cheval_uid=1729792075692;
select hippodrome.* from hippodrome where code like '% laval %'; 

/**
 * recherche des lignes de participation orphelines
 */
SELECT p.course_dateCourse, p.course_rc, p.numero FROM participation p  WHERE NOT EXISTS (SELECT 1 FROM course c WHERE c.dateCourse = p.course_dateCourse AND c.rc = p.course_rc);
/**
 * supression des participant et hippodrome non utilisés
 */
delete FROM cheval   WHERE NOT EXISTS (SELECT 1 FROM participation p WHERE cheval.uid = p.cheval_uid);
SELECT * FROM participation  WHERE cheval_uid =1640475654104;

delete FROM entraineur  WHERE NOT EXISTS (SELECT 1 FROM participation p WHERE entraineur.uid = p.entraineur_uid);
SELECT * FROM participation  WHERE entraineur_uid =1640475673769;

delete FROM jockey  WHERE NOT EXISTS (SELECT 1 FROM participation p WHERE jockey.uid = p.jockey_uid);


delete FROM hippodrome  WHERE NOT EXISTS (SELECT 1 FROM course p WHERE hippodrome.uid = p.hippodrome_uid);
SELECT * FROM course x WHERE x.hippodrome_uid =1641222490232;



UPDATE course SET hippodrome_uid=1640776391373 WHERE hippodrome_uid=1729898299323;
/**
 * cette requete permet de réaliser un no like;
 **/

SELECT *  FROM entraineur  WHERE NOT EXISTS (SELECT 1 FROM entraineur p WHERE entraineur.uid=p.uid AND (p.nom is null or p.nom like '% %'));


SELECT *  FROM entraineur  WHERE NOT EXISTS (SELECT 1 FROM entraineur p WHERE entraineur.uid=p.uid AND (p.id is null or p.id like '% ' and p.id like ' %'));
SELECT *  FROM entraineur  WHERE NOT EXISTS (SELECT 1 FROM entraineur p WHERE entraineur.uid=p.uid AND ( p.code is null OR p.code like '% ' and p.code like ' %'));
SELECT * FROM jockey  WHERE NOT EXISTS (SELECT 1 FROM jockey p WHERE jockey.uid=p.uid and (p.id is null or p.id like '% 'and p.id like ' %'));
SELECT * FROM jockey  WHERE NOT EXISTS (SELECT 1 FROM jockey p WHERE jockey.uid=p.uid and (p.code is null or p.code like '% 'and p.code like ' %'));
SELECT * FROM cheval a  WHERE NOT EXISTS (SELECT 1 FROM cheval b WHERE a.uid=b.uid and (b.id is null or b.id like '% ' and b.id like ' %'));
SELECT * FROM cheval a  WHERE NOT EXISTS (SELECT 1 FROM cheval b WHERE a.uid=b.uid and (b.code is null or b.code like '% ' and b.code like ' %'));
SELECT * FROM hippodrome a  WHERE NOT EXISTS (SELECT 1 FROM hippodrome b WHERE a.uid=b.uid and (b.code is null or b.code like '% ' and b.code like ' %'));

SELECT * FROM cheval where code = ' allthetime ';
SELECT * FROM entraineur WHERE code = ' a-ch-mary a-c-mary ';
/**
 * recherche de doublons
 */
select count(*) as doublon, entraineur.* from entraineur group by code having count(*) >1;
select count(*) as doublon, jockey.* from jockey group by code having count(*) >1;
select count(*) as doublon, cheval.* from cheval group by code having count(*) >1 ORDER BY nom;

SELECT * from cheval where code IN (SELECT code FROM cheval group by pere,mere,code having count(*) >1);


select c.dateCourse,c.rc , h.nom , c.typeschevaux, p.numero FROM course c, participation p, hippodrome h WHERE p.cheval_uid = 1641087212683 
                                                       AND c.dateCourse = p.course_dateCourse 
                                                       AND c.rc = p.course_rc  
                                                       AND c.hippodrome_uid =h.uid ;
                                                      
select c.dateCourse,c.rc , h.nom  FROM course c, hippodrome h WHERE c.dateCourse = 1481846400000 AND c.hippodrome_uid =h.uid ;

select * from Jockey where code like '%nunez%' order by code;
select * from Entraineur where code like '%vita%' order by code;
vacuum;


update participation set jockey_uid =1730163766235 where jockey_uid in(1731665323572);



select h.nom, * from participation pa, hippodrome h, course c WHERE pa.entraineur_uid is not null
															and NOT EXISTS (SELECT 1 FROM entraineur p WHERE pa.entraineur_uid=p.uid) 
															and  c.dateCourse =pa.course_dateCourse and c.rc=pa.course_rc 
															and h.uid=c.hippodrome_uid  order by course_dateCourse ;
														
select h.nom, * from participation pa, hippodrome h, course c WHERE pa.jockey_uid     is not null
															and NOT EXISTS (SELECT 1 FROM jockey p     WHERE pa.jockey_uid    =p.uid)
															and  c.dateCourse =pa.course_dateCourse and c.rc=pa.course_rc 
															and h.uid=c.hippodrome_uid  order by course_dateCourse ;
														
select p.* from participation p, course c where p.course_dateCourse=c.dateCourse and p.course_rc=c.rc and course_dateCourse<1629590400000 and p.gainEntraineur is null and c.courue=1;


SELECT c.typecourse_uid ,max(p.numero) FROM participation p, course c	WHERE c.dateCourse=p.course_dateCourse AND c.rc=p.course_rc GROUP BY c.typecourse_uid;	

SELECT * FROM course WHERE course.typecourse_uid IS null

SELECT avg (p.eloCheval), avg (p.eloEntraineur), avg (p.eloJockey),min(p.eloCheval),max (p.eloCheval),	min(p.eloEntraineur),max (p.eloEntraineur),min(p.eloJockey),max (p.eloJockey),
       min(p.gainCheval),max (p.gainCheval),	min(p.gainEntraineur),max (p.gainEntraineur),min(p.gainJockey),max (p.gainJockey) FROM participation p, course c
				where p.course_dateCourse =c.dateCourse AND p.course_rc =c.rc 
				AND courue=1 
				and typeCourse_uid=5
				and typesChevaux=7
				and ageMin>3
				and ageMax<=10
				order by nbParticipants asc, dateCourse desc limit 1000;
			
			
			
SELECT * FROM participation WHERE eloEntraineur =-2147483648;
SELECT c.typecourse_uid, c.dotation ,p.* FROM participation p,course c WHERE p.course_dateCourse =c.dateCourse AND p.course_rc =c.rc AND entraineur_uid =1728684407487 ORDER BY c.typecourse_uid ASC ,c.dateCourse ASC , c.rc ASC;
				
SELECT  COUNT(dotation),  dotation FROM course GROUP BY dotation ORDER BY dotation desc;														
														
select * from participation pa WHERE pa.cheval_uid     is not null and NOT EXISTS (SELECT 1 FROM cheval p     WHERE pa.cheval_uid    =p.uid) order by course_dateCourse;
select * from participation pa WHERE                                   NOT EXISTS (SELECT 1 FROM course p     WHERE pa.course_dateCourse=p.dateCourse and pa.course_rc=p.rc) order by course_dateCourse;

                               
/**
 * raz elo et gain
 */
update participation set gainCheval=null, gainEntraineur=null, gainJockey=NULL ,eloCheval=null, eloEntraineur=null, eloJockey=NULL WHERE course_dateCourse >=1204761600000;

/**
 * 
 */
explain query plan select hippodrome_uid,count(hippodrome_uid) from course join participation on
							participation.course_dateCourse =course.dateCourse AND
							participation.course_rc = course.rc 
							where participation.cheval_uid=1640472438614 group by hippodrome_uid;

/**
 * menage
 */
vacuum;
pragma wal_checkpoint(truncate);

analyze;

explain query plan select hippodrome_uid,count(hippodrome_uid) from course join participation on
							participation.course_dateCourse =course.dateCourse AND
							participation.course_rc = course.rc 
							where participation.cheval_uid=1640472438614 group by hippodrome_uid;
						
						
explain query plan select hippodrome_uid,count(hippodrome_uid) from course , participation WHERE
							participation.course_dateCourse =course.dateCourse AND
							participation.course_rc = course.rc AND 
							participation.cheval_uid=1640472438614 
							 group by hippodrome_uid;

explain query plan select hippodrome_uid,count(hippodrome_uid) from course , participation WHERE
							course.dateCourse=participation.course_dateCourse  AND
							course.rc=participation.course_rc  AND 
							participation.cheval_uid=1640472438614 
							 group by hippodrome_uid;	

						