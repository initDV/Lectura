// Rejoue des expressions PostgreSQL en WASM local, sans réseau ni données d'utilisateur.
import { join } from 'node:path';
import { cle, enregistrer, existant, lire, racine, tech } from './commun.mjs';
const { PGlite } = await import(join(racine,'sql/node_modules/@electric-sql/pglite/dist/index.js'));
const db = await PGlite.create();
const fichier = 'doc/src/sgml/func.sgml';
const pin = lire(join(tech,'postgres.pin')).match(/\b[a-f0-9]{40}\b/u)[0];
const corpus = lire(join(tech,'postgres',fichier));
const chapitres = {
  logical:'Logique booléenne', comparison:'Comparaisons SQL', math:'Fonctions numériques', string:'Chaînes SQL',
  binarystring:'Chaînes d’octets SQL', bitstring:'Chaînes de bits SQL', matching:'Expressions régulières SQL',
  formatting:'Formats de données', datetime:'Calendrier et temps SQL', enum:'Types énumérés SQL',
  geometry:'Objets géométriques SQL', net:'Types réseau SQL', textsearch:'Recherche textuelle SQL',
  uuid:'Identifiants UUID', xml:'Valeurs XML', json:'Valeurs JSON et chemins', sequence:'Séquences SQL',
  array:'Tableaux SQL', range:'Intervalles SQL', aggregate:'Agrégats SQL', window:'Fenêtres SQL',
  srf:'Ensembles générés', conditional:'Expressions conditionnelles', subquery:'Sous-requêtes SQL',
};
const entites = s => s.replace(/&(amp|lt|gt|quot|apos|nbsp|thinsp|minus);/gu,(_,x)=>({amp:'&',lt:'<',gt:'>',quot:'"',apos:"'",nbsp:' ',thinsp:' ',minus:'-'}[x]));
const retireBalises = s => entites(s.replace(/<indexterm[\s\S]*?<\/indexterm>/gu,'').replace(/<[^>]*>/gu,'').replace(/\s+/gu,' ').trim());
const leTexte = s => retireBalises(s).replace(/ \[/gu,' [').replace(/\( +/gu,'(').replace(/ +\)/gu,')').replace(/ +,/gu,',');
const version = livre => `https://github.com/postgres/postgres/blob/${pin}/${livre}`;
const lettres = {'+':'addition','-':'soustraction','*':'produit','/':'division','^':'puissance','%':'reste','|/':'racine carrée','||/':'racine cubique','@':'valeur absolue','&':'et binaire','|':'ou binaire','#':'ou exclusif','~':'complément','<<':'décalage gauche','>>':'décalage droite','||':'concaténation','<':'inférieur','>':'supérieur','<=':'inférieur ou égal','>=':'supérieur ou égal','=':'égalité','<>':'différence','!=':'différence','->':'extraction directe','->>':'extraction en texte','#>':'extraction par chemin','#>>':'chemin rendu en texte','#-':'retrait par chemin','&&':'intersection','&<':'borne droite au plus','&>':'borne gauche au moins','-|-':'adjacence','@>':'contient l’opérande droit','<@':'inclus dans l’opérande droit','<<=':'inclus ou égal','>>=':'contient ou égal','?':'clé présente','?|':'au moins une clé','?&':'toutes les clés','@@':'prédicat de recherche','@?':'existence sur le chemin','<->':'distance','^@':'commence par','~~':'motif LIKE','!~~':'négation de LIKE','~~*':'motif ILIKE','!~~*':'négation de ILIKE','~*':'motif insensible à la casse','!~':'motif absent','!~*':'motif absent hors casse','<^':'au-dessous','>^':'au-dessus','?#':'teste l’intersection','?-':'alignement horizontal','?|=':'parallelisme','?||':'segments parallèles','?-|':'perpendicularité','?=':'égalité géométrique','##':'point le plus proche','<=>':'distance de séparation','~=':'même géométrie','<<|':'entièrement sous','|>>':'entièrement au-dessus','&<|':'ne dépasse pas vers le haut','|&>':'ne dépasse pas vers le bas','*=':'égalité de représentation','*<>':'différence de représentation'};
const dejaEvenement = new Set(['pg_sleep','pg_sleep_for','pg_sleep_until','random','random_normal','setseed','clock_timestamp','statement_timestamp','transaction_timestamp','now','timeofday','gen_random_uuid','uuidv4','uuidv7','setval','nextval','currval','lastval','to_regrole','convert','convert_from','convert_to','jsonb_populate_record','xmlroot','xpath_table','query_to_xml','query_to_xmlschema','query_to_xml_and_xmlschema','table_to_xml','table_to_xmlschema','table_to_xml_and_xmlschema','cursor_to_xml','cursor_to_xmlschema','database_to_xml','database_to_xmlschema','schema_to_xml','schema_to_xmlschema','database_to_xml_and_xmlschema','schema_to_xml_and_xmlschema']);
const sensibles = /(?:^pg_(?!database_size$|relation_size$|table_size$|total_relation_size$|size_pretty$|size_bytes$|column_size$|column_compression$)|(?:file|lo_import|lo_export|password|digest|md5|sha[1-9]|crypt|passwd|replication|reload|terminate|backend_pid|advisory|promote|cancel|read_file|write_file|execute|program|dblink))/iu;
const nuances = {
  abs:'Écart à zéro, indépendamment du signe.', cbrt:'Racine cubique réelle.', mod:'Reste de la division selon PostgreSQL.',
  div:'Quotient entier tronqué vers zéro.', sign:'Code du signe : négatif, nul ou positif.', trunc:'Tronque les décimales au lieu d’arrondir.',
  power:'L’exposant est le deuxième argument.', width_bucket:'Renvoie le numéro d’une classe ; commence à 1 dans la plage.',
  bit_count:'Compte les bits égaux à 1.', octet_length:'Compte les octets, pas les caractères Unicode.',
  char_length:'Compte les caractères, non les octets.', length:'La longueur dépend du type de l’argument.',
  overlay:'Remplace un segment à la position indiquée, numérotée à partir de 1.',
  ltrim:'Retire du bord gauche les caractères du second argument ; ce n’est pas un préfixe à retirer mot pour mot.',
  rtrim:'Retire du bord droit les caractères indiqués.', btrim:'Retire des deux bords chaque caractère autorisé à être supprimé.',
  split_part:'Index positif à partir de 1 ; index négatif en partant de la fin.',
  position:'Indice à partir de 1 ; 0 indique une absence.', strpos:'Position de la première occurrence, en caractères.',
  left:'Prend les premiers caractères ; une longueur négative laisse de côté la fin.',
  right:'Prend les derniers caractères ; une longueur négative laisse de côté le début.',
  quote_literal:'Produit la représentation SQL d’un littéral ; pour une valeur fournie de l’extérieur, préférer les paramètres liés.',
  quote_nullable:'Pour la valeur nulle, renvoie le texte NULL au lieu d’une valeur SQL nulle.',
  reverse:'Inverse l’ordre des caractères.', regexp_count:'Compte les correspondances non chevauchantes du motif.',
  jsonb_typeof:'Distingue la nature JSON de la valeur SQL nulle.', json_typeof:'La chaîne « null » décrit un null JSON, distinct du NULL SQL.',
  jsonb_array_length:'Lit le nombre d’éléments au niveau externe du tableau.', jsonb_set:'Construit une nouvelle valeur JSON ; ne modifie pas l’argument initial.',
  array_lower:'Renvoie le premier indice de la dimension demandée, qui n’est pas toujours 1.',
  array_upper:'Renvoie le dernier indice de la dimension demandée.',
  cardinality:'Compte tous les éléments du tableau, même s’il a plusieurs dimensions.',
  array_ndims:'Compte les dimensions, et non les éléments.', array_length:'Longueur d’une dimension donnée ; une dimension absente donne NULL.',
  array_positions:'Renvoie tous les indices où la valeur correspond, pas seulement le premier.',
  lower_inc:'Teste si la borne inférieure appartient à l’intervalle.', upper_inc:'Teste si la borne supérieure appartient à l’intervalle.',
  isempty:'Un intervalle vide contient zéro point, mais n’est pas NULL.',
  date_bin:'Aligne une date sur le début d’une classe de durée fixe, relativement à une origine.',
  make_date:'Assemble année, mois et jour.', make_interval:'Assemble les composantes d’une durée.',
  justify_hours:'Réexprime des groupes de 24 h en jours.', justify_days:'Réexprime des groupes de 30 jours en mois.',
  age:'Calcule une différence calendaire, avec années et mois plutôt qu’un simple nombre de secondes.',
  inet_merge:'Renvoie le plus petit réseau commun qui contient les deux opérandes.', network:'Ramène une adresse IP au préfixe de son réseau.',
  netmask:'Extrait un masque de réseau sous forme d’adresse.', hostmask:'Isole les bits de la partie hôte.',
  regexp_split_to_array:'Découpe selon un motif et conserve le résultat dans un tableau.', regexp_split_to_table:'Place chaque morceau dans une ligne distincte.',
  string_to_array:'Découpe selon un séparateur littéral et forme un tableau.', string_to_table:'Découpe une chaîne en lignes via un séparateur littéral.',
  json_array_elements:'Ouvre le tableau JSON en une ligne par élément ; les éléments restent en JSON.',
  unnest:'Ouvre un tableau SQL en plusieurs lignes, dans l’ordre de stockage.',
};
const aliases = s=>s.replaceAll('_',' ');
const vieux = (nom,rub) => existant(nom,`SQL ${nom}`,`fonction ${nom}`,`fonction SQL ${nom}`,`${nom} SQL`,`${nom} PostgreSQL`,`${nom} en SQL`,`${nom} en PostgreSQL`,`${aliases(nom)} SQL`,`${aliases(nom)} PostgreSQL`,`${nom} ${rub}`);
const prochain = new Set();
const fiches = [];
const exceptions = new Map();
const geometrieTypes = new Set(['point','line','lseg','box','path','polygon','circle']);
const numeriques = ['numeric','integer','smallint','bigint','real','double precision','numeric_type','integral_type'];
const typage = new Map(Object.entries({ text:"'pomme:Riz:thé:pomme'::text", character:"'Forêt'::text", name:"'calepin'::name", boolean:'true::boolean', interval:"'2 days 28 hours 13 minutes'::interval", date:"date '2027-03-17'", 'timestamp with time zone':"timestamptz '2027-03-17 15:34:52+02'", 'timestamp without time zone':"timestamp '2027-03-17 15:34:52'", timestamp:"timestamp '2027-03-17 15:34:52'", time:"time '15:34:52'", inet:"inet '192.0.2.73/27'", cidr:"cidr '192.0.2.0/27'", macaddr:"macaddr '02:11:22:33:44:55'", macaddr8:"macaddr8 '02:11:22:33:44:55:66:77'", bytea:"decode('0b393f0d','hex')", bit:"B'10010110'", 'bit varying':"B'10010110'::varbit", uuid:"'57f7a5c6-c58a-508c-bf92-21a58fb68448'::uuid", json:"'[8,{\"r\":\"noix\"},null,2]'::json", jsonb:"'[8,{\"r\":\"noix\"},null,2]'::jsonb", xml:"xmlparse(document '<bourse><lot>bleu</lot><lot>vert</lot></bourse>')", anyarray:'ARRAY[8,3,5,3,2]', anycompatiblearray:'ARRAY[8,3,5,3,2]', anycompatible:'3', anyelement:'3', anyrange:"int4range(3,12,'[)')", anymultirange:"'{[3,12),[14,18)}'::int4multirange", tsvector:"to_tsvector('simple','brique folle ocre brique')", tsquery:"to_tsquery('simple','brique & ocre')", regconfig:"'simple'::regconfig"}));
const valeursN = (s,idx,nom) => idx===0?(/^(?:acos|asin|atanh|ln|sqrt|log|log10|acosh)/u.test(nom)?nom==='acosh'?'2.75':'0.643':s.includes('int')?'37':'-8.274'):idx===1?s.includes('int')?'3':'2.5':'1';
const choisit = (tp,i,nm,nom) => {
  const t0=tp.toLowerCase();
  const param=nm.toLowerCase();
  if(numeriques.includes(t0)) return /start$|index$|position|offset/u.test(param)?'2':/count|length|precision|scale/u.test(param)?'3':valeursN(t0,i,nom);
  if(t0==='text' || t0==='character') {
    if(/type|unit|field/u.test(param) && /date|time|extract/u.test(nom))return "'month'";
    if(nom==='encode')return "'hex'";
    if(nom==='decode')return i===0?"'7ac1f0'":"'hex'";
    if(/format/u.test(param))return "'YYYY-MM-DD'";
    if(/separator|delimiter|split/u.test(param))return "':'";
    if(/flags?/u.test(param)||/flag/u.test(param))return "'i'";
    if(/pattern|chars?|substring|from|search/u.test(param)&&i>0)return /regexp/u.test(nom)?"'p[o-z]+(me)?'":"'pomme'";
    if(/new|replacement|overlay|replace/i.test(param)&&i>0)return "'mil'";
    if(/encoding|dest_encoding|src_encoding/u.test(param))return "'UTF8'";
    if(param==='zone')return "'UTC'";
    if(/path/u.test(param))return "'{0}'";
    if(/normalize|unistr/u.test(nom))return "'safran'";
    if(nom==='decode')return i===0?"'7ac1f0'":"'hex'";
    if(nom==='encode')return "'hex'";
    if(/json_extract_path/u.test(nom))return "'1'";
    if(/^to_tsvector|^to_tsquery|^plainto_tsquery|^phraseto_tsquery|^websearch_to_tsquery/u.test(nom))return "'arbre cobalt ocre arbre'";
    return i===0?typage.get(t0):i===1?"'POM'":"'riz'";
  }
  if(t0.endsWith('[]')) {
    const tp0=t0.slice(0,-2);
    if(tp0==='text')return "ARRAY['pomme','thé','mil']";
    if(tp0==='bytea')return "ARRAY[decode('22','hex'),decode('5e','hex')]";
    return 'ARRAY[7,2,9,7,5]';
  }
  if (geometrieTypes.has(t0)) {
    switch(t0){case'point':return i===0?"point(2,5)":"point(8,1)";case'line':return i===0?"line(point(2,5),point(8,1))":"line(point(1,1),point(1,7))";
      case'lseg':return i===0?"lseg(point(2,5),point(8,1))":"lseg(point(2,1),point(9,8))";
      case'box':return i===0?"box(point(2,5),point(8,1))":"box(point(7,3),point(11,9))";
      case'path':return i===0?"path '[(2,5),(8,1),(9,7)]'":"path '[(3,2),(5,4),(7,1)]'";
      case'polygon':return "polygon '((2,5),(8,1),(9,7))'";
      case'circle':return i===0?"circle(point(8,5),3)":"circle(point(9,2),4)";}
  }
  if(i>0 && t0==='interval') return "'1 day 5 hours'::interval";
  if(i>0 && t0==='inet') return "inet '192.0.2.81/28'";
  if(i>0 && t0==='anyrange') return "int4range(8,19,'[)')";
  return typage.get(t0);
};
const types = (s) => {
  const ans = [];
  // Le SGML comporte parfois deux présentations (SQL et fonction). Uniquement
  // des arguments réellement typés, sans interpréter la prose ou les indexterms.
  for(const mot of s.matchAll(/(?:(?:<parameter>([^<]+)<\/parameter>)\s*)?<type>([^<]+)<\/type>/gu)) ans.push([entites(mot[1]||''),entites(mot[2]).trim()]);
  return ans;
};
const listeEntre = (literal) => {
  const candidates = [...literal.matchAll(/'(?:[^']|'')*'|\b-?\d+(?:\.\d+)?\b|\b(?:true|false|NULL)\b/giu)];
  return candidates.length ? candidates.slice(0,7).map(([m])=>m[0]==="'"?m:m.startsWith("'")?m.slice(1,-1):/^-?\d+(?:\.\d+)?$/u.test(m)?Number(m):m.toUpperCase()==='NULL'?null:m) : [literal];
};
const sauf = /\b(?:UPDATE|DELETE|INSERT|DROP|CREATE|LOAD|COPY|SET\s+ROLE|TRUNCATE|REVOKE|GRANT|MERGE|ALTER|DO|VACUUM|ANALYZE|EXPLAIN|CALL|REFRESH)\b|\/\*|--/iu;
function sqlExpression(s){
  const masque=s.replace(/'(?:[^']|'')*'/gu,"''").replace(/"[^"]*"/gu,'""');
  return s.length>0&&s.length<380&&!masque.includes(';')&&!sauf.test(masque)&&!sensibles.test(masque);
}
const affiche = v => v===null?'NULL':typeof v==='number' ? Number(v.toPrecision(7)) : typeof v==='string' ? v : JSON.stringify(v);
const planType = (c) => {
  if (c===null) return 'valeur nulle';
  if (typeof c==='boolean') return 'booléen';
  if (typeof c==='number') return 'nombre';
  if (Array.isArray(c)) return 'tableau';
  if (typeof c==='object') return 'document';
  return 'texte ou représentation du type';
};
await db.exec(`SET timezone = 'UTC'; SET datestyle = 'ISO, YMD'; SET default_text_search_config = 'pg_catalog.simple'; CREATE TYPE teinte AS ENUM ('cendre','sable','craie'); CREATE TEMP TABLE relevés (nom text NOT NULL, valeur numeric, groupe text); INSERT INTO relevés VALUES ('a',5,'x'),('b',3,'y'),('c',9,'x'),('d',NULL,'y'),('e',3,'x');`);
async function resultat(e, source = '') {
  if (!sqlExpression(e))return null;
  try {
    const requete=`SELECT ${e} AS resultat${source} LIMIT 7`;
    const r=await db.query(requete,[],{ rowMode:'array' });
    if (!r.rows.length||!r.fields.length) return null;
    const brut=r.rows.map(a=>a[0]);
    const resultat=brut.flatMap(x=>Array.isArray(x)?[x.map(affiche)]:[affiche(x)]);
    if(resultat.some(x=>typeof x==='string'&&(x.length>135||/^\s*<\?xml|[\u0000-\u0008]/u.test(x))))return null;
    return {requete,brut,resultat};
  } catch (e0) {
    if ((exceptions.get(e0.code||e0.constructor.name)||0)===0) console.warn(e0.code, e0.message, e);
    exceptions.set(e0.code||e0.constructor.name,(exceptions.get(e0.code||e0.constructor.name)||0)+1);return null;
  }
}

for (const [chap, corps] of [...corpus.matchAll(/<sect1 id="functions-([a-z-]+)">([\s\S]*?)<\/sect1>/gu)].map(a=>a.slice(1))) {
  const rubrique=chapitres[chap]; if(!rubrique||['sequence','logical','window','subquery'].includes(chap))continue;
  for(const m of corps.matchAll(/<para role="func_signature">([\s\S]+?)<\/para>([\s\S]+?)<\/row>/gu)) {
    const sig0=m[1].replace(/<indexterm[\s\S]*?<\/indexterm>/gu,''), debut = sig0.split('<returnvalue>')[0];
    const sig = leTexte(debut), retour = retireBalises(sig0.match(/<returnvalue>([\s\S]*?)<\/returnvalue>/u)?.[1]||'');
    const fonctions = [...debut.matchAll(/<function>([\w]+)<\/function>\s*\(/gu)].map(a=>a[1]);
    const opér = [...debut.matchAll(/<literal>([\s\S]+?)<\/literal>/gu)].map(a=>retireBalises(a[1])).filter(s=>s.length>0);
    const op = fonctions.length?null:opér.join(' ');
    const f=fonctions[0]||'';
    const selonChapitre = {matching:{'~':'correspondance de motif'}, net:{'<<':'réseau strictement inclus','>>':'réseau qui contient strictement'},
      geometry:{'+':'translation de la forme','-':'translation inverse','*':'rotation et échelle','/':'rotation et échelle inverses','~':'contient la forme'}};
    const opNom = selonChapitre[chap]?.[op]||lettres[op]||(/^[A-Z]+(?: [A-Z]+){0,3}$/u.test(op||'')?op:null);
    if (!f&&!opNom || sensibles.test(f) || dejaEvenement.has(f) || f && vieux(f,rubrique)) continue;
    if (/^(?:jsonb?_build|jsonb?_object|jsonb?_array|jsonb?_path)/u.test(f)&&f.endsWith('_tz'))continue;
    const k0=f?f.replace(/^char_length$/u,'character_length').replace(/^ceiling$/u,'ceil').replace(/^pow$/u,'power').replace(/^substr$/u,'substring').replace(/^strpos$/u,'position'):`${chap}-${op==='!='?'<>':op}`;
    if(prochain.has(k0) || !sig || !retour || !f && vieux(opNom,rubrique))continue;
    const exDocs = [...m[2].matchAll(/<literal>([\s\S]*?)<\/literal>\s*<returnvalue>/gu)].map(a=>leTexte(a[1])).filter(s=>f?s.startsWith(f+'('):s.includes(op));
    const arg = types(debut);
    const examples = [];
    if(f&&arg.length<7){
      const vals=arg.map(([nm,t0],i)=>choisit(t0,i,nm,f));
      const required=debut.includes('[')?types(debut.split('[')[0]).length:arg.length;
      if(required>0&&!vals.slice(0,required).some(v=>v===undefined)) examples.push([`${f}(${vals.slice(0,required).join(', ')})`,'']);
      if(required<vals.length&&!vals.some(v=>v===undefined)) examples.push([`${f}(${vals.join(', ')})`,'']);
      if(!vals.length) {
        if(chap==='aggregate') examples.push([`${f}(valeur)`, ' FROM relevés']);
        else if(/\(\)/u.test(sig)) examples.push([`${f}()`,'']);
      }
      if (chap==='aggregate') {
        const type0=vals.length===2?'valeur,groupe':'valeur';
        examples.unshift([`${f}(${type0})`, ' FROM relevés']);
      }
      if(chap==='enum') examples.unshift([`${f}('sable'::teinte)`,'']);
    }
    if(op&&arg.length) {
      const vals=arg.map(([nm,t0],i)=>choisit(t0,i,nm,''));
      if(vals.every(s=>s!==undefined)) {
        if(vals.length===2)examples.push([`${vals[0]} ${op} ${vals[1]}`,'']);
        else if(vals.length===1)examples.push([`${op} ${vals[0]}`,'']);
      }
    }
    for(const s of exDocs)examples.push([s,'']);
    let choisi;
    for (const [e, source] of examples) {
      const r=await resultat(e, source);
      if(r){choisi={...r,expr:e,doc:exDocs.includes(e),source};break;}
    }
    if(!choisi)continue;
    const key=f||`${chap}-${cle(opNom)}${opNom===op?'':`-${cle(retour)}`}`;
    const titre = f ? `${f}() · PostgreSQL` : `${op} · ${rubrique}`;
    const a1 = f ? [`fonction PostgreSQL ${f}`,`fonction SQL ${aliases(f)}`] : [`opérateur PostgreSQL ${opNom} dans ${rubrique}`,`opérateur SQL ${opNom} en ${rubrique}`];
    const voie = choisi.resultat.map(v=>typeof v==='string'?v:JSON.stringify(v)).join(' ; ');
    const exemplesValeurs=listeEntre(choisi.expr);
    const code=choisi.expr.length>55?(f?`${f}(${arg.map(([v,t0])=>v||t0).slice(0,4).join(', ')})`:sig):choisi.expr;
    const note=nuances[f]||(!f?`Le symbole ${op} prend ce sens dans « ${rubrique} » : ${opNom}.`:null);
    const natureSortie=planType(choisi.brut[0]);
    const tirage = /^(?:array_sample|array_shuffle)$/u.test(f) ? 'Exemple d’un tirage : un nouvel appel peut modifier l’ordre ou les éléments retenus. ' : '';
    const desc=`${note?note+' ':''}${tirage}Sur PostgreSQL, ${choisi.expr}${choisi.source ? ' sur les données fictives des relevés' : ''} donne ${voie.length>180?voie.slice(0,177)+'…':voie}. ${choisi.resultat.length>1?`${choisi.resultat.length} lignes renvoyées dans cette exécution.`:`Type annoncé : ${retour}.`}`;
    fiches.push({cle:`pg-${cle(key)}`,rubrique,nom:titre,alias:a1,description:desc,pied:`PostgreSQL · ${retour}`,source:{ref:'PostgreSQL 17',url:version(fichier),path:`functions-${chap} · ${sig}`, ...(choisi.doc?{exemple:'Expression de la documentation PostgreSQL'}:{})},
      verification:{requete:choisi.requete,resultat:choisi.resultat},
      figure:{modele:'trace',entrees:exemplesValeurs,appel:code,valeurs:choisi.resultat.flatMap(v=>Array.isArray(v)?v:[v]),texte:`${choisi.resultat.length>1?'lignes':'sortie'} · ${natureSortie} · ${retour}`}});
    prochain.add(k0);
  }
}
await db.close();
console.log('Exécutions refusées puis remplacées',Object.fromEntries(exceptions.entries()));
enregistrer('sql',fiches);
