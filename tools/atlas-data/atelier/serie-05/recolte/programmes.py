"""Vérifie les exemples Python et NumPy sur des objets littéraux, sans E/S externes."""
from functools import partial, reduce
from itertools import islice
from pathlib import Path, PurePosixPath
import array, base64, binascii, bisect, calendar, cmath, codecs, collections, copy, csv, dataclasses, datetime, decimal, enum, fnmatch, fractions, functools, heapq, inspect, io, ipaddress, itertools, json, math, numbers, operator, os, re, statistics, string, struct, textwrap, unicodedata, urllib.parse, warnings
import numpy as np
from numpy import polynomial as poly

D=Path(os.environ.get('LECTURA_FONDS','/tmp/lectura-fonds-atlas'))
R=Path(os.environ.get('LECTURA_RECOLTE',str(D/'recolte')))
assert np.__version__=='2.2.6'
source_python='https://docs.python.org/3.11/library/'
source_numpy='https://numpy.org/doc/2.2/reference/generated/'

# Un même comportement de type n’est pas décliné à la fois pour str, bytes,
# bytearray et np.char. Les variantes qui ont une sémantique propre le sont.

def obj(x):
    if isinstance(x,np.ndarray):return obj(x.tolist())
    if isinstance(x,np.generic):return obj(x.item())
    if isinstance(x,np.dtype):return str(x)
    if isinstance(x,bytes):return '0x'+x.hex(' ')
    if isinstance(x,float):return float(f'{x:.7g}') if math.isfinite(x) else str(x)
    if isinstance(x,complex):return f'{obj(x.real)}{obj(x.imag):+g}j'
    if isinstance(x,dict):return {str(a):obj(b) for a,b in x.items()}
    if isinstance(x,(tuple,list)):return [obj(q) for q in x]
    if isinstance(x,(str,int,bool)) or x is None:return x
    if isinstance(x,range):return list(islice(x,18))
    if isinstance(x,(datetime.date,datetime.time,datetime.timedelta,PurePosixPath,decimal.Decimal,fractions.Fraction,ipaddress.IPv4Address,ipaddress.IPv6Address,ipaddress.IPv4Network,ipaddress.IPv6Network,re.Pattern)):
        return str(x)
    if hasattr(x,'__next__'):return [obj(t) for t in islice(x,18)]
    if isinstance(x,(set,frozenset)):return [obj(t) for t in sorted(x,key=str)]
    return repr(x)[:90]


def flat(v):
    if isinstance(v,list):return [y for p in v for y in flat(p)]
    if isinstance(v,dict):return [f'{a}={b}' for a,b in v.items()]
    return [v]


def key(s):return re.sub(r'[^a-z0-9-]', '-', s.lower()).replace('--','-').strip('-')

def phrase(x,maxlen=203):
    a=json.dumps(x,ensure_ascii=False,separators=(',',':'))
    return a[:maxlen-1]+'…' if len(a)>maxlen else a


fiches=[]

def add_fiche(module,name,exp,exem,pairs,rubrique,qualified, lien='', namespace=''):
    entree, ret = pairs
    val=obj(ret); visible=flat(val)
    in0=flat(obj(entree))
    if not visible or not in0 or len(visible)>120 or len(in0)>320:return
    shape=''
    if isinstance(ret,np.ndarray):shape=' × '.join(map(str,ret.shape)); mode='matrice' if ret.ndim==2 and ret.shape[1]<=7 else 'trace'
    else:mode='trace'
    res=f'Résultat : {phrase(val)}.'
    figure=dict(modele=mode,entrees=in0[:18],valeurs=visible[:22],appel=exem,texte=shape+' · forme de sortie' if shape else type(ret).__name__+' · valeur obtenue',pas=ret.shape[1] if mode=='matrice' else None)
    if mode=='matrice':figure['titreX']='argument(s) de l’exemple'
    api=qualified or name
    cmd=module+'.'+name if not namespace else namespace+'.'+name
    oral=cmd.replace('_',' ').replace('.',' ')
    alias=[f'{api} Python {oral}', f'{api} {name.replace("_"," ")} du module {module.replace("."," ")}'] if not module.startswith('numpy') else [f'opération NumPy {oral.removeprefix("numpy ")}',f'fonction NumPy {cmd.replace("numpy.","")}']
    titre=cmd +' — '+rubrique.lower()
    descr=f'{exp} Exemple : {exem}. {res}'+(f' Forme de sortie : {shape}.' if shape else '')
    fiches.append(dict(cle=key(cmd),rubrique=rubrique,nom=titre,alias=alias,description=descr,pied=exem,source=dict(ref='NumPy 2.2.6' if module.startswith('numpy') else 'Python 3.11',url=lien or source_python+module.split('.')[0]+'.html#'+cmd,path=cmd),
       verification=dict(expression=exem,resultat=val,entrees=obj(entree)),figure=figure))


# Les fonctions sont lues dans ce fichier, pas évaluées depuis une source externe.
chaines={
 'capitalize':('élAN des ÎLES',(), 'Met la première lettre en casse de titre et abaisse le reste.'),
 'casefold':('Weiß ÉTÉ',(), 'Produit une forme de comparaison Unicode plus agressive que lower.'),
 'center':('mil',(13,'~'), 'Centre le texte dans une zone de largeur donnée.'),
 'count':('millet mil mil',( 'mil',0,11), 'Compte les correspondances non chevauchantes dans la tranche.'),
 'endswith':('Annexe.svg',(('.png','.svg'),), 'Teste l’un des suffixes candidats.'),
 'expandtabs':('x\t27\troi',(5,), 'Développe les tabulations jusqu’à la prochaine colonne multiple du pas.'),
 'find':('banane mûre',('ane',), 'Renvoie le premier indice ou −1 ; index lève une exception lorsque la recherche échoue.'),
 'format_map':('{fruit} · {prix} pièces',({'fruit':'mangue','prix':7},), 'Résout les champs dans un objet de correspondance.'),
 'isalnum':('École27',(), 'Vrai pour une chaîne non vide composée de lettres et de caractères numériques.'),
 'isalpha':('Île',(), 'Teste l’appartenance des caractères aux catégories Unicode de lettres.'),
 'isascii':('été → jour',(), 'Teste que tous les caractères sont dans le jeu ASCII.'),
 'isdecimal':('٣٠',(), 'Teste la catégorie des chiffres décimaux Unicode.'),
 'isdigit':('₇²',(), 'Admet certains chiffres non décimaux, comme le deux en exposant.'),
 'isnumeric':('⅞',(), 'Admet aussi d’autres caractères Unicode ayant une valeur numérique.'),
 'isidentifier':('forêt_matin',(), 'Vérifie la forme lexicale d’un identifiant ; les mots réservés demandent un contrôle séparé.'),
 'isprintable':('fin\tligne',(), 'Une tabulation ne compte pas comme caractère imprimable.'),
 'isspace':('\u00a0\n\t',(), 'Teste les espaces au sens Unicode, y compris des séparateurs non ASCII.'),
 'istitle':('La Nuit Claire',(), 'Vérifie le motif de casse titre caractère par caractère.'),
 'join':(' · ',(['mil','noix','café'],), 'Ajoute le séparateur seulement entre les éléments de la séquence.'),
 'ljust':('Tableau',(12,'_'), 'Remplit à droite pour justifier à gauche.'),
 'partition':('lot:ocre:6',(':',), 'Rend un triplet qui conserve le premier séparateur.'),
 'removeprefix':('préprévision',('pré',), 'Retire un seul préfixe complet, pas une collection de caractères.'),
 'removesuffix':('archive.tar.gz',('.gz',), 'Retire uniquement le suffixe complet demandé.'),
 'replace':('nord nord nord',('nord','est',2), 'Le compteur limite les remplacements aux premières occurrences.'),
 'rfind':('pivoine pivot',('pi',), 'Cherche le dernier indice de sous-chaîne.'),
 'rpartition':('An:mois:jour',(':',), 'Rend un triplet qui conserve le dernier séparateur.'),
 'rsplit':('plan cours atelier',(' ',1), 'Découpe depuis le bord droit, jusqu’à la limite donnée.'),
 'splitlines':('x\ry\r\nz\n',(True,), 'Découpe selon les frontières de lignes en conservant ici les fins de ligne.'),
 'startswith':('204-atelier',('atelier',4), 'Teste le préfixe à partir de l’indice de départ choisi.'),
 'strip':('xxyocrex',('xy',), 'Retire tout caractère autorisé aux deux bords ; pas une sous-chaîne entière.'),
 'swapcase':('Boîte À Notes',(), 'Inverse les deux casses là où une correspondance existe.'),
 'title':('café et forêt',(), 'Donne la casse titre selon les frontières Unicode prises par la méthode.'),
 'translate':('une noix et du riz',({ord('x'):'·',ord('u'):None},), 'Applique une table indexée par code Unicode, autorisant suppressions et remplacements.'),
 'zfill':('-78',(7,), 'Insère les zéros après le signe et avant le reste.'),
}
for n,(s,args,exp) in chaines.items():
    z=getattr(s,n)(*args);ex=f'{s!r}.{n}({", ".join(map(repr,args))})'
    add_fiche('stdtypes',n,exp,ex,([s,*args],z),'Traitement de chaînes','méthode',source_python+'stdtypes.html#str.'+n,'str')

A=[7,2,5,2,-1,11];B=[2,6,3,1,7,-2]
D0=[('sucre',7),('riz',3),('sucre',2),('thé',8),('riz',4)]
T=[.16,1.35,3.77,2.48,-1.51,6.1,11.8,-.03,2.2]
F=[2.2,.4,2.9,4.6,1.8,-.7,6.3,2.1,5.2]
words=['MIL','Teck','bleu','Riz','pomme']
text='étoffe claire; graines fines; riz sec'

jeu = {
 'itertools': ('Parcours et itérateurs', {
    'accumulate':((A,operator.mul), 'Calcule ici les produits cumulés, un par préfixe.'),
    'chain':((('jaune','bleu'),range(4,7), 'cc'), 'Parcourt les sources successivement, sans les mélanger.'),
    'combinations':((['ouest','nord','est','sud'],2), 'Choisit des paires sans répéter un élément ni distinguer les ordres.'),
    'combinations_with_replacement':((['A','B','C'],2), 'Le même indice de la source peut être choisi deux fois.'),
    'compress':((words,[1,1,0,1,0]), 'Garde les valeurs dont le sélecteur correspondant est vrai.'),
    'count':((5.3,.44), 'Un flux potentiellement infini avance du pas indiqué.'),
    'cycle':((['X','Z','Y'],), 'Rejoue le tampon du parcours après la fin du premier tour.'),
    'dropwhile':((lambda x:x<5,[2,4,9,1,7,3]), 'Écarte le préfixe tant que le prédicat tient, puis garde le reste.'),
    'filterfalse':((lambda x:x%2==0,A), 'Garde précisément les éléments qui rendent le prédicat faux.'),
    'groupby':((['a','a','b','a','c','c','b'],), 'Groupe les plages successives, pas toutes les valeurs égales à travers la séquence.'),
    'islice':((range(2,31),2,13,3), 'Découpe un itérateur par indices non négatifs et par pas.'),
    'pairwise':((['Alpha','bêta','gamme','zèbre'],), 'Associe chaque élément à son voisin suivant ; les paires se chevauchent.'),
    'permutations':((['Q','M','Z'],2), 'Les variations ordonnées de deux indices sont distinctes.'),
    'product':((['t1','t2'],[8,9,10]), 'Le produit cartésien combine chaque choix du premier ensemble avec chaque choix du suivant.'),
    'repeat':(('ok',5), 'Renvoie plusieurs fois le même objet.'),
    'starmap':((math.gcd,[(18,12),(36,25),(21,14)]), 'Déballe chaque tuple en arguments du même appel.'),
    'takewhile':((lambda x:x<8,[2,7,3,8,1,5]), 'Le premier échec du prédicat marque la fin du résultat.'),
    'tee':((iter([5,3,9,11]),3), 'Trois itérateurs peuvent avancer séparément sur le même flux.'),
    'zip_longest':((['ocre','noir'],[3,5,7,8]), 'L’itération continue jusqu’à la source la plus longue, avec remplissage des positions absentes.'),
 }),
 'statistics': ('Récapituler des observations', {
     'harmonic_mean':(([1.3,2.8,4.4,6.6],),'Inverse de la moyenne des inverses ; une petite valeur pèse davantage.'),
     'geometric_mean':(([1.8,2.7,5.3,8.8],),'Moyenne adaptée aux facteurs multiplicatifs positifs.'),
     'median_grouped':(([1,2,2,2,3,4,4,4,4,5,6],1),'Interpôle une médiane à l’intérieur d’une classe de largeur donnée.'),
     'multimode':(([2,3,5,3,2,7,8,2,3],),'Retourne toutes les valeurs les plus fréquentes, dans l’ordre de rencontre.'),
     'quantiles':((T,),'Découpe une distribution empirique en classes d’effectifs comparables selon la méthode choisie.'),
     'pvariance':((T,),'Utilise le diviseur N pour décrire toute cette population.'),
     'variance':((T,),'Utilise le diviseur N−1 comme estimation de variance à partir d’un échantillon.'),
     'correlation':((T,F),'Rapporte la covariance aux écarts types pour mesurer une association linéaire.'),
     'linear_regression':((T,F),'Donne pente et intercept de la droite de moindres carrés.'),
 }),
 'textwrap': ('Mises en ligne de texte', {
   'wrap':(('une mangue mûre puis deux poires',13),'Renvoie une liste de lignes ; la coupure utilise une largeur en caractères.'),
   'fill':(('café doux sur la terrasse',11),'Renvoie les lignes séparées par des sauts dans un unique texte.'),
   'dedent':(('    entête\n      petit détail\n    suite',),'Retire l’indentation commune tout en conservant les retraits relatifs.'),
   'indent':(('aube\n\nnuit','→ '),'Ajoute le préfixe aux lignes qualifiées ; par défaut les lignes vides sont ignorées.'),
   'shorten':(('le thé infuse dans une carafe',21),'Normalise les espaces et garde des mots entiers avant le marqueur de fin.'),
 }),
 'unicodedata': ('Propriétés Unicode', {
   'bidirectional':(('م',),'Retourne la classe Unicode utilisée par l’algorithme de direction du texte.'),
   'category':(('∰',),'Donne la catégorie générale de ce point de code.'),
   'combining':(('\u0323',),'Rend la classe canonique de combinaison, utile pour l’ordre des diacritiques.'),
   'decimal':(('٩',),'Convertit en valeur numérique le chiffre décimal Unicode fourni.'),
   'decomposition':(('Ǻ',),'Donne la décomposition stockée dans les données Unicode, sous forme de codes.'),
   'east_asian_width':(('ワ',),'Rend la classe de largeur est-asiatique, et non une mesure en pixels.'),
   'lookup':(('ROSE',),'Recherche le caractère par son nom enregistré dans Unicode.'),
   'mirrored':(('(',),'Indique qu’un caractère est susceptible d’être miroité selon le sens de présentation.'),
   'name':(('∴',),'Retourne le nom Unicode, lorsqu’il existe.'),
   'numeric':(('⅖',),'Convertit un caractère à valeur numérique, y compris une fraction.'),
   'ucd_3_2_0':((),''),
 }),
 'calendar': ('Calendrier civil', {
   'monthrange':((2031,11),'Retourne le jour de semaine du premier du mois, puis le nombre de jours du mois.'),
   'monthcalendar':((2027,2),'Renvoie des semaines ; le zéro marque une case extérieure au mois.'),
   'leapdays':((1993,2025),'Compte les années bissextiles entre la première année incluse et la dernière exclue.'),
   'weekday':((2031,11,12),'Le jour de semaine est numéroté de zéro (lundi) à six (dimanche).'),
   'isleap':((2100,),'Dans le calendrier grégorien, les années séculaires sont bissextiles seulement si divisibles par 400.'),
   'timegm':(((2027,5,1,7,30,12,0,0,0),),'Interprète les composantes comme UTC pour calculer un horodatage.'),
 }),
 'base64': ('Représentations d’octets', {
   'b85encode':((b'MIL\x00\xf2\xaa',),'Représente des octets via un alphabet Base85, par groupes.'),
   'a85encode':((b'\x00\x00\x00\x00Riz',),'Le dialecte Ascii85 peut compacter un bloc de quatre octets nuls.'),
   'b32hexencode':((b'nuage\x0c\x9a',),'Utilise l’alphabet étendu en hexadécimal de Base32, distinct de l’alphabet ordinaire.'),
   'urlsafe_b64encode':((b'\xfb\xff\xe6\xf1',),'Remplace les deux caractères réservés de l’alphabet base64 par des caractères pratiques dans un chemin URL.'),
 }),
 'binascii': ('Représentations d’octets', {
   'crc_hqx':((b'Lectura|20',65535),'Applique le polynôme CRC-CCITT avec une valeur initiale fournie.'),
   'hexlify':((b'nO\x89\x00',b':'),'Encode chaque octet par deux chiffres hexadécimaux avec séparateur optionnel.'),
   'b2a_qp':((b'tab\t et \xff\n',),'Montre des octets non imprimables avec l’encodage quoted-printable.'),
 }),
 'fnmatch': ('Filtres de chemins', {
   'filter':((['dev/a.mjs','dev/b.txt','doc/r.mjs','lire.md'],'dev/*.mjs'),'Sélectionne les chaînes selon un motif de type shell ; aucune exploration de dossiers.'),
   'fnmatchcase':(('Livre.SVG','*.svg'),'Force une comparaison sensible à la casse, y compris sur une plateforme qui normalise les noms.'),
 }),
 'ipaddress': ('Calculs sur adresses', {
   'summarize_address_range':((ipaddress.ip_address('192.0.2.13'),ipaddress.ip_address('192.0.2.53')),'Couvre les deux bornes incluses par une partition en réseaux CIDR.'),
   'collapse_addresses':(([ipaddress.ip_network(s) for s in ['198.51.100.0/26','198.51.100.64/26','198.51.100.128/27'] ],),'Fusionne des préfixes adjacents quand ils composent un unique préfixe valide.'),
 }),
 'urllib.parse': ('Construction d’adresses URL', {
   'urlsplit':(('https://example.org:8443/notes?tri=titre#haut',),'Sépare schéma, autorité, chemin, requête et fragment ; ne valide pas la confiance du lien.'),
   'urljoin':(('https://example.org/cours/intro.html','../planches.svg'),'Résout une référence relative par rapport à une adresse de base.'),
   'urldefrag':(('https://example.org/cours?q=7#figure',),'Sépare le fragment du reste de la référence.'),
   'urlencode':(([('q','été clair'),('couleur','bleu/or'),('q','mil')],),'Prépare une chaîne de requête depuis des paires, en conservant les clés répétées.'),
   'parse_qs':(('q=mil&q=thé&tri=date&c=',),'Regroupe par clé ; une valeur vide est omise par défaut.'),
   'quote_plus':(('bleu azur/+é',),'Encode le texte pour un champ de requête et rend l’espace par +.'),
 }),
 'heapq': ('Files de priorité', {
   'heapify':(([7,4,2,1,9,3,0,12,5],),'Réorganise la liste en tas en place sans la trier entièrement.'),
   'heappushpop':(([2,4,3,5],1),'Insère une valeur et retire le minimum du tas après insertion.'),
   'heapreplace':(([2,4,3,5],1),'Retire le minimum initial puis insère la nouvelle valeur.'),
   'merge':(([1,5,7,8],[2,4,6,9]),'Fusionne des sources déjà triées en consommant chaque entrée à la demande.'),
   'nlargest':((3,[2,5,9,1,7,3,8]),'Sélectionne les trois plus grands en ordre décroissant.'),
 }),
 'bisect': ('Position dans un tableau trié', {
   'bisect_left':(([1,4,4,4,8,13],4),'Retourne l’indice avant les entrées égales.'),
   'bisect_right':(([1,4,4,4,8,13],4),'Retourne l’indice après toutes les entrées égales.'),
   'insort_left':(([1,4,4,4,8,13],5),'Insère au point déduit par dichotomie, en décalant ce qui suit.'),
 }),
 'struct': ('Agencement binaire', {
    'pack':(('>hHB',-4,4099,7),'Écrit des valeurs dans l’ordre d’octets et avec la taille fixés par le format.'),
    'unpack':(('<hBx',b'\xfe\xff\x05\x00'),'Lit deux champs dans un tampon de taille exacte en sautant un octet.'),
    'calcsize':(('<hHI2x',),'Calcule la taille de la structure sans construire de tampon.'),
    'iter_unpack':(('>H',b'\x00\x04\x08\x01\x00\x20'), 'Découpe des enregistrements fixes successifs et dépaquette chacun.'),
 }),
}
modules={m.__name__:m for m in (itertools, statistics,textwrap,unicodedata,calendar,base64,binascii,fnmatch,ipaddress,urllib.parse,heapq,bisect,struct)}

for module,(rubr,items) in jeu.items():
  mo=modules[module]
  for n,(args,exp) in items.items():
    if not exp:continue
    l=list(copy.deepcopy(args)) if n!='tee' else [iter([5,3,9,11]),3]
    ret=getattr(mo,n)(*l)
    if n=='groupby':ret=[(label,list(g)) for label,g in ret]
    if n in ('insort_left','heapify'):ret=l[0]
    if n in ('heappushpop','heapreplace'):ret=[ret,l[0]]
    if n=='tee':l=[[5,3,9,11],3];ret=[list(z) for z in ret]
    if n in ('count','cycle'):ret=list(islice(ret,9))
    args_ap=['prédicat' if inspect.isfunction(x) else 'produit' if x is operator.mul else 'pgcd' if x is math.gcd else repr(x) if not hasattr(x,'__next__') else repr([5,3,9,11]) for x in args]
    entree=[('prédicat' if inspect.isfunction(a) else a.__name__ if callable(a) else a if not hasattr(a,'__next__') else [5,3,9,11]) for a in args]
    ex=f'{n}({", ".join(args_ap)})'
    add_fiche(module,n,exp,ex,(entree,ret),rubr,'fonction',source_python+('urllib.parse.html' if module=='urllib.parse' else module+'.html')+'#'+module+'.'+n)

# Ateliers courts exécutés tels qu’écrits. Environnement fermé : pas de fichier,
# d’accès réseau, ni de texte provenant d’une documentation à exécuter.
fp=PurePosixPath('cours/tech/feuillet.tar.gz'); dt=datetime.datetime(2027,11,14,19,38,33,622000,tzinfo=datetime.timezone(datetime.timedelta(hours=2)))
bag=collections.Counter(['mil','riz','mil','orge','riz','mil','fonio']); queue=collections.deque(['bleu','ocre','vert','gris'],maxlen=6)
extra=[
 ('pathlib','with_suffix','Modifie le dernier suffixe en préservant les segments précédents.','fp.with_suffix(".xz")', ['cours','tech','feuillet.tar.gz','.xz']),
 ('pathlib','suffixes','Lit la succession des suffixes d’un même nom.','fp.suffixes',['feuillet.tar.gz']),
 ('pathlib','stem','Ôte le dernier suffixe du nom.','fp.stem',['feuillet.tar.gz']),
 ('pathlib','is_relative_to','Compare lexicalement les segments du chemin ; ne consulte pas le disque.','fp.is_relative_to("cours/tech")',['cours/tech','cours/tech/feuillet.tar.gz']),
 ('pathlib','relative_to','Retire un préfixe de segments valide ou lève une erreur.','fp.relative_to("cours")',['cours/tech/feuillet.tar.gz','cours']),
 ('pathlib','with_name','Remplace seulement le dernier segment.','fp.with_name("index.md")',['cours/tech/feuillet.tar.gz','index.md']),
 ('pathlib','match','Applique un motif ancré à des segments de fin quand il est relatif.','fp.match("tech/*.gz")',['cours/tech/feuillet.tar.gz','tech/*.gz']),
 ('pathlib','parents','Renvoie une suite d’ancêtres calculés lexicalement.','list(fp.parents)',['cours/tech/feuillet.tar.gz']),
 ('pathlib','parts','Décompose le chemin par segments sans opération sur le disque.','fp.parts',['cours/tech/feuillet.tar.gz']),
 ('datetime','isocalendar','L’année ISO de la semaine peut différer de l’année civile.','datetime.date(2027,1,1).isocalendar()',[2027,1,1]),
 ('datetime','toordinal','Numérote les jours en partant du premier janvier de l’an un.','dt.date().toordinal()',[2027,11,14]),
 ('datetime','fromisocalendar','Reconstruit une date d’après année ISO, semaine et jour ISO.','datetime.date.fromisocalendar(2026,53,6)',[2026,53,6]),
 ('datetime','astimezone','Conserve l’instant et ajuste les champs visibles au nouveau fuseau.','dt.astimezone(datetime.timezone.utc).isoformat()',['2027-11-14T19:38:33.622+02:00','UTC']),
 ('datetime','replace','Construit une autre valeur calendaire changeant un champ sans calculer de durée écoulée.','dt.replace(minute=0).isoformat()',['19:38:33','minute = 0']),
 ('datetime','timestamp','Convertit une date avec fuseau en secondes depuis l’époque Unix.','dt.timestamp()',['2027-11-14T19:38:33.622+02:00']),
 ('datetime','total_seconds','Inclut les jours et fractions de seconde, contrairement au simple champ seconds.','datetime.timedelta(days=2,seconds=9,microseconds=280000).total_seconds()',[2,9,280000]),
 ('datetime','strptime','Analyse une chaîne selon une directive de format explicite.','datetime.datetime.strptime("07-11-2027","%d-%m-%Y")',['07-11-2027','%d-%m-%Y']),
 ('datetime','isoformat','Sérialise les champs de date et décalage ; le niveau de précision est réglable.','dt.isoformat(timespec="minutes")',['2027-11-14','19:38:33.622','+02:00']),
 ('collections','most_common','Retourne des paires élément-compte triées par fréquence.','bag.most_common(3)',['mil','riz','mil','orge','riz','mil','fonio']),
 ('collections','elements','Déroule les éléments autant de fois que le compteur l’indique pour un compte positif.','list(collections.Counter(mil=3,thé=1,noix=0).elements())',[3,1,0]),
 ('collections','subtract','Soustrait des comptes en conservant les résultats négatifs.','(lambda c:(c.subtract({"riz":4,"mil":1}),dict(c))[1])(bag.copy())',['riz=2','mil=3','−4 riz','−1 mil']),
 ('collections','rotate','Déplace des éléments entre les deux bords de la deque.','(lambda d:(d.rotate(2),list(d))[1])(queue.copy())',['bleu','ocre','vert','gris',2]),
 ('collections','extendleft','Ajoute le flux un par un au bord gauche ; l’ordre apparent des ajouts est inversé.','(lambda d:(d.extendleft(["blanc","miel"]),list(d))[1])(queue.copy())',['bleu','ocre','vert','gris','blanc','miel']),
 ('collections','chainmap','La lecture cherche de gauche à droite, et le premier dictionnaire a priorité.','dict(collections.ChainMap({"lot":8},{"lot":3,"date":"mardi"}))',['lot=8','lot=3','date=mardi']),
 ('fractions','limit_denominator','Cherche une fraction voisine avec une borne sur le dénominateur.','fractions.Fraction("3.1415926").limit_denominator(60)',['3.1415926',60]),
 ('decimal','quantize','Arrondit à l’exposant choisi selon un mode explicite.','decimal.Decimal("6.285").quantize(decimal.Decimal("0.01"),rounding=decimal.ROUND_HALF_EVEN)',['6.285','0.01','au pair']),
 ('decimal','next_plus','Donne le plus petit nombre représentable strictement supérieur dans ce contexte.','decimal.Context(prec=4).next_plus(decimal.Decimal("3.199"))',[4,'3.199']),
 ('decimal','normalize','Supprime les zéros finals du coefficient sans changer la valeur dans cet exemple.','decimal.Decimal("3.145000").normalize()',['3.145000']),
 ('decimal','scaleb','Décale l’échelle décimale en ajoutant un exposant entier.','decimal.Decimal("4.278").scaleb(3)',['4.278',3]),
 ('decimal','fma','Calcule le produit-somme sans arrondir le produit intermédiaire.','decimal.Context(prec=5).fma(decimal.Decimal("4.871"),decimal.Decimal("2.733"),decimal.Decimal("-13.31"))',['4.871','2.733','-13.31',5]),
 ('re','fullmatch','Vérifie que toute la chaîne appartient au motif au lieu de chercher une sous-chaîne.','bool(re.fullmatch(r"[A-Z]{2}-\d{3}","AZ-541"))',['[A-Z]{2}-\\d{3}','AZ-541']),
 ('re','finditer','Renvoie des objets de correspondance ; les intervalles gardent leurs positions.','[x.span() for x in re.finditer(r"\d+","p5 lg12 zz765")]', ['chiffres successifs','p5 lg12 zz765']),
 ('re','groupdict','Récupère les groupes nommés dans un dictionnaire.','re.match(r"(?P<quai>[A-Z]+)(?P<voie>\d+)","B12").groupdict()',['B12','quai','voie']),
 ('re','subn','Rend le nouveau texte et le nombre de substitutions effectives.','re.subn(r"[0-9]+","X","c31 r2 z770",count=2)',['c31 r2 z770','X',2]),
 ('re','escape','Échappe la ponctuation particulière d’une chaîne utilisée comme portion littérale d’un motif.','re.escape("prix (en €)?")',['prix (en €)?']),
 ('csv','dictreader','Associe aux champs leurs noms de colonnes en en-tête.','list(csv.DictReader(io.StringIO("nom;prix\\nsel;4\\nriz;9"),delimiter=";"))',['nom;prix','sel;4','riz;9']),
 ('csv','quoting','Un séparateur au milieu d’un champ cité ne délimite pas une nouvelle colonne.','list(csv.reader(io.StringIO(\'a,"sel, fin",7\\n\')))', ['a,"sel, fin",7']),
 ('string','capwords','Découpe en mots blancs, capitalise chaque mot puis joint par une espace.','string.capwords("tRois    MANGUES   et riz")',['tRois    MANGUES   et riz']),
 ('string','template','Substitue les clés de paramètres comme texte, avec un dollar doublé pour un dollar littéral.','string.Template("$unite : $$ $montant").substitute(unite="taxe",montant=7)',['$unite','$$','$montant','taxe',7]),
 ('io','stringio','Manipule une mémoire de caractères comme une source de lecture.','io.StringIO("café\\nvert").readline()',['café','vert']),
 ('io','bytesio','Manipule un tampon d’octets en mémoire, sans encodage implicite.','io.BytesIO(b"ABCD").read(3)',['ABCD',3]),
]
for mod,name,exp,exemple,entrees in extra:
    resultat=eval(exemple)  # chaîne littérale au-dessus, jamais une entrée externe
    add_fiche(mod,name,exp,exemple,(entrees,resultat),'Objets de la bibliothèque Python','méthode')

### NumPy : éprouvettes multi-axes de forme connue. Une opération n’est retenue
### que si elle réussit sur son domaine et offre une sortie distincte.
A0=np.array([[2,5,7,9],[12,18,23,28],[33,37,41,56]],dtype=int)
A1=np.array([[7,3,5,2],[13,5,18,1],[31,6,2,17]],dtype=int)
A2=np.array([[3,-2,8.5,11],[1.1,np.nan,-4,5],[7,2.9,6.4,3.7]])
A3=np.array([7,4,5,2,6,3,2,4,8,1,9,3])
plus=np.array([.4,1.1,2.4,3.8,8.5,.7,.28])
pts=np.array([-2.1,-1.7,-.5,.19,.41,.78,1.58,2.27,3.83])
I0=np.array([2,0,1,0]);I1=np.array([2,3,0,1]); IDX=(I0,I1)
mat=np.array([[3.2,-1.3,.42],[.4,3.21,.76],[1.12,2.3,4.8]])
mi=np.array([[3.32,1.21,-1.05],[.3,4.15,1.13],[2.26,1.35,3.52]])
Y0=np.linspace(.15,1.92,12).reshape(3,4)

numpy_cas = [
 ('Axe, pas et ordre', 'ndim size shape reshape ravel transpose swapaxes moveaxis squeeze expand_dims roll rollaxis flip fliplr flipud rot90 resize tile repeat broadcast_to broadcast_shapes broadcast_arrays ascontiguousarray asfortranarray result_type can_cast common_type',
  {'reshape':(A0,(2,6)),'ravel':(A0.T,), 'swapaxes':(A0,0,1), 'moveaxis':(A0.reshape(3,2,2),2,0), 'squeeze':(A0.reshape(3,1,4),1), 'expand_dims':(A0,-1), 'roll':(A0,3,1),'rollaxis':(A0.reshape(3,2,2),2,0),'flip':(A0,0),'rot90':(A0,1),'resize':(A0,(2,7)),'tile':(A0[0],(3,2)), 'repeat':(A0[1],(2,1,4,1)), 'broadcast_to':(A0[0],(3,4)), 'broadcast_shapes':((3,1,4),(1,4)), 'broadcast_arrays':(A0[0:1],A1[:,:1]),'ascontiguousarray':(A0.T,), 'asfortranarray':(A0,), 'result_type':(np.int16,np.float32),'can_cast':(np.dtype('uint8'),np.dtype('int16')),'common_type':(A0.astype('int8'),A1.astype('float32'))}),
 ('Indice et sélection','take take_along_axis put_along_axis extract compress place put choose where select nonzero flatnonzero argwhere unravel_index ravel_multi_index diagonal trace diag_indices tril_indices triu_indices indices ix_ mask_indices searchsorted argpartition count_nonzero argmax argmin nanargmax nanargmin',
  {'take':(A0,[3,1,3],1),'take_along_axis':(A0,np.array([[0,3],[1,1],[2,0]]),1),'extract':(A1%3==0,A0),'compress':([True,False,True],A0,0),'choose':(np.array([0,2,1,0]),[A0[0],A0[1],A0[2]]),'where':(A1<5,A0,-A1),'select':([A1<6,A1>11],[A0,10*A1],-2),'nonzero':(A1%3==0,), 'flatnonzero':(A1%3==0,), 'argwhere':(A1%3==0,), 'unravel_index':([2,8,3,5],A0.shape), 'ravel_multi_index':(IDX,A0.shape), 'diagonal':(A0,1),'diag_indices':(3,), 'tril_indices':(4,0,5),'triu_indices':(4,1,4),'indices':((2,3),), 'ix_':([2,0], [2,1,4]), 'mask_indices':(4,np.tril,-1),'searchsorted':(plus.copy().sort() if False else np.sort(plus), [.36,2.8,9.1]),'argpartition':(A1,1),'axis_sort':(A1,), 'nanargmax':(A2,1),'nanargmin':(A2,1),'count_nonzero':(A1>8,1)}),
 ('Rendre des tableaux composés','append concatenate stack hstack vstack dstack column_stack block split array_split delete insert pad trim_zeros sort argsort lexsort unique unique_counts isin union1d intersect1d setdiff1d setxor1d',
  {'append':(A0[1],[6,8]), 'concatenate':((A0[:,:2],A1[:,1:]),1),'stack':((A0[1],A1[2],A0[0]),1),'hstack':((A0[:,:2],A1[:,2:]),),'vstack':((A0[1],A1[1],A0[0]),),'dstack':((A0[:2,:2],A1[:2,:2]),),'column_stack':((A0[0],A1[2],A0[2]),),'block':([[A0[:2,:2],A1[:2,:2]],[A1[2:,:2],A0[2:,:2]]],),'split':(A0,2,1),'array_split':(A0,3,1), 'delete':(A0,1,1),'insert':(A0,1,[4,7,12],1),'pad':(A0,((1,0),(2,1)),'reflect'), 'trim_zeros':([0,0,1,0,2,0,0,0,3,0,0],'fb'), 'sort':(A1,0),'argsort':(A1,1),'lexsort':((A1[1],A1[2]),), 'unique':(A3,),'unique_counts':(A3,), 'isin':(A0,[15,5,28,3]), 'union1d':(A0,A1), 'intersect1d':(A0,A1), 'setdiff1d':(A0,A1), 'setxor1d':(A0,A1)}),
 ('Réductions vectorisées','all any allclose isclose array_equal array_equiv nan_to_num signbit isfinite isinf isnan isneginf isposinf isnat nansum nanprod nancumsum nancumprod sum prod cumsum cumprod count_nonzero mean nanmean median nanmedian ptp max min nanmax nanmin amax amin average std var nanstd nanvar quantile nanquantile percentile nanpercentile trapezoid diff ediff1d gradient corrdiff cov corrcoef average bincount histogram histogram2d digitize histogram_bin_edges',
  {'all':(A1%2>0,1),'any':(A1%7==0,0),'allclose':([3.2,2.1],[3.20001,2.10001]),'isclose':([3.2,2.1,9.0,7.3],[3.199999,2.08,9.0,7.299999]),'array_equal':(A0[:,:2],A1[:,:2]),'array_equiv':([[2,5,7],[2,5,7]],[2,5,7]),'nan_to_num':([2,np.nan,np.inf,-np.inf,-3],),'signbit':([-1,1.17,-0.,0.,-2.5],),'isfinite':(A2,), 'isinf':([2,np.nan,np.inf,-np.inf],),'isnan':(A2,),'isneginf':([2,np.nan,np.inf,-np.inf],),'isposinf':([2,np.nan,np.inf,-np.inf],),'isnat':(np.array(['2027-11-03','NaT','2027-12-01'],dtype='datetime64[D]'),),'nancumsum':(A2,1),'nancumprod':(A2,1),'cumsum':(A1,1),'cumprod':(A1,1),'ptp':(A0,1),'average':(A3,None,np.linspace(.15,1.25,12)),'quantile':(A0,[.2,.45,.77],1),'nanquantile':(A2,[.35,.62],0),'percentile':(A0,[25,40,59],1),'nanpercentile':(A2,[25,42],1),'trapezoid':(A1[0],A0[0]),'diff':(A0,2,1),'ediff1d':(A1,9,-3), 'gradient':(A1.astype(float),),'cov':(A1,), 'corrcoef':(A1,), 'bincount':(A3,), 'histogram':(T,[-2,0,1.5,3.25,5,9,12]), 'histogram2d':(T,F,3), 'digitize':(A3,[2,4,7,11]),'histogram_bin_edges':(T,'sturges')}),
 ('Éléments numériques et conversions','absolute fabs rint trunc floor ceil fix modf frexp ldexp copysign spacing nextafter maximum minimum fmax fmin clip saturate heaviside sinc reciprocal floor_divide divmod remainder fmod hypot angle unwrap multiply power float_power logaddexp logaddexp2 cbrt deg2rad isreal iscomplex real_if_close imag real conj gcd lcm sign positive negative packbits unpackbits bitwise_count bitwise_and bitwise_or bitwise_xor bitwise_not left_shift right_shift',
  {'absolute':([3+4j,-5+1j,-2-1j],),'modf':(pts,),'frexp':(plus,),'ldexp':(plus,[2,-3,1,0,-2,3,5]),'copysign':(plus,[-1,1,-0.,0.,-1,1,1]),'spacing':([1.,51.,1e-9,1e9],),'nextafter':([.0,.4,12.,-20.],[1.,1.,-5.,-11.]), 'maximum':(A2,A1),'minimum':(A2,A1),'fmax':(A2,A1),'fmin':(A2,A1),'clip':(A0,8,35),'heaviside':([-1.2,.0,.9,-.05,.01],.23),'reciprocal':(plus,),'floor_divide':(A1-4,A0%7+1),'divmod':(A1-4,A0%7+1),'remainder':(A1-4,A0%7+1),'fmod':(A1-4,A0%7+1),'hypot':(A0[0],A1[0]),'angle':([1+3j,-1+.2j,-2-3j],True),'unwrap':([.1,.8,1.1,2.4,-2.9,-2,-1.4,3.0,-2.4,-2],),'power':(plus, [1,2,3,4,.5,-1,-2]), 'float_power':(A0[0],[-1,-2,-3,.5]),'logaddexp':(pts,np.array([2,1,-2,-3,0,3.1,2.1,1.5,2.1])), 'logaddexp2':(plus,plus[::-1]),'isreal':([1+0j,2+3j,.3j,.43],),'iscomplex':([1+0j,2+3j,.3j,.43],),'real_if_close':([1+1e-16j,2-1e-15j],),'imag':([2+5j,-4+7j,3-6j],),'real':([2+4j,-8+2j,4-3j],),'conj':([2+5j,-4+7j,3-6j],),'gcd':(A0[1],A1[1]),'lcm':(A0[1],A1[1]),'packbits':([1,0,0,1,1,0,0,1,0,0,1,1],),'unpackbits':(np.array([132,71,208],dtype='uint8'),),'bitwise_count':(np.array([71,132,208,31],dtype='uint8'),),'bitwise_not':(np.array([71,132,208,31],dtype='uint8'),),'left_shift':(A1[0],[3,1,2,3]),'right_shift':(A0[2],[2,3,1,4])}),
 ('Construire des tableaux','arange linspace logspace geomspace zeros_like ones_like full_like eye diag diagflat tri triu tril identity vander frombuffer fromiter fromstring fromfunction meshgrid coprime kron',
  {'arange':(-3,11,3),'linspace':(-1.3,2.5,8),'logspace':(-2.2,1.7,9),'geomspace':(.12,25.5,8),'zeros_like':(A0,), 'ones_like':(A0,), 'full_like':(A0,3.8),'eye':(3,5,1),'diag':(A1[0],-1),'diagflat':(A0[:2,:2],1),'tri':(4,4,-1),'triu':(A1,1),'tril':(A0,0),'identity':(4,), 'vander':([.31,.67,1.5],4),'frombuffer':(b'\x07\xff\x01\x03\x05\x42',np.dtype('<i2')),'fromiter':(iter(A3.tolist()),float,9),'fromstring':('4, 6.3, -2.2, 5',),'fromfunction':(lambda i,j:2*i-j,(3,4)), 'meshgrid':([2,4,6,8],[1,3,7]),'kron':(A0[:2,:2],A1[:2,:2])}),
 ('Algèbre de tableaux','dot vdot vecdot inner outer tensordot einsum einsum_path matmul matvec vecmat cross diagonal trace convolve correlate interp sort_complex',
   {'dot':(A0,A1.T),'vdot':(A0[:2,:2]+2j,A1[:2,:2]-1j),'vecdot':(A0[:2,:2]+2j,A1[:2,:2]-1j),'inner':(A0[:2],A1[:2]),'outer':(A0[1],A1[1]),'tensordot':(A0,A1,([1],[1])),'einsum':('ij,jk->ik',A0,A1.T),'einsum_path':('ij,jk,kl->il',A0,A1.T,np.arange(6).reshape(3,2)),'matmul':(A0,A1.T),'matvec':(A0,A1[1]),'vecmat':(A1[:,1],A0),'cross':(A0[:,:3],A1[:,:3]),'diagonal':(A0,-1),'trace':(A0,0),'convolve':(A0[0],A1[2]),'correlate':(A0[0],A1[2],'full'),'interp':([.7,1.2,2.6,3.2],[0,1,2,4],[0,5,6,3]), 'sort_complex':([7+5j,2+7j,2+3j,-1+2j,-5+.3j],)}),
 ('Outils d’algèbre linéaire','det slogdet inv pinv solve lstsq matrix_rank norm matrix_norm vector_norm svd svdvals eig eigvals eigh eigvalsh cholesky qr cond matrix_power multi_dot tensorinv tensorsolve',
   {'det':(mat,), 'slogdet':(mat[::-1],),'inv':(mat,), 'pinv':(A1.astype(float),), 'solve':(mat,[3.8,-5.3,6.6]),'lstsq':(A1.T,[7.3,2.3,7.8,1.8]), 'matrix_rank':(A0,), 'matrix_norm':(mat,'fro'),'norm':(mat,), 'vector_norm':(mat,1), 'svd':(mat,), 'svdvals':(A0,), 'eig':(mat,), 'eigvals':(mat,), 'eigh':(mat@mat.T,), 'eigvalsh':(mat@mat.T,), 'cholesky':(mat@mat.T,), 'qr':(A0,),'cond':(mat,), 'matrix_power':(mat,2),'multi_dot':((mat,mi,mat),), 'tensorinv':(np.eye(4).reshape(2,2,2,2),), 'tensorsolve':(np.eye(4).reshape(2,2,2,2),A0[:2,:2])}),
 ('Transformées discrètes','fft ifft rfft irfft fft2 ifft2 rfft2 irfft2 fftn ifftn rfftn irfftn hfft ihfft fftshift ifftshift fftfreq rfftfreq',
  {'fft':(A0[0],),'ifft':([4+0j,1+2j,-2+1j,1-2j],),'rfft':(A1[0],),'irfft':([2+0j,3+2j,-1+0j],),'fft2':(A1,),'ifft2':(A1,),'rfft2':(A1,),'irfft2':(A1,), 'fftn':(A1.reshape(2,2,3),),'ifftn':(A1.reshape(2,2,3),),'rfftn':(A1.reshape(2,2,3),),'irfftn':(A1.reshape(2,2,3),),'hfft':([4+0j,1+2j,-1+0j],),'ihfft':(A1[1],),'fftshift':(A1,),'ifftshift':(A1,),'fftfreq':(12,.2),'rfftfreq':(14,.24)}),
]
ops_fr={
 'take_along_axis':'Pour chaque ligne, prélève des indices qui lui sont propres.', 'take':'Utilise le même jeu d’indices le long de l’axe choisi.',
 'extract':'Lit les éléments là où la condition est vraie après aplatissement.', 'where':'Choisit élément par élément entre deux entrées selon un masque.',
 'choose':'Utilise un indice de choix par position parmi plusieurs tableaux candidats.', 'select':'La première condition vraie fournit la valeur du résultat.',
 'flatnonzero':'Indices linéaires où les données ne valent pas zéro.', 'argwhere':'Un tuple d’indices par donnée répondant au masque.',
 'unravel_index':'Convertit un indice linéaire en coordonnées de tableau.', 'ravel_multi_index':'Passe des coordonnées multi-axes à des indices linéaires.',
 'moveaxis':'Déplace un axe en gardant l’ordre relatif de tous les autres.', 'expand_dims':'Insère un axe de longueur un à l’emplacement donné.', 'squeeze':'Retire un axe singleton sans perdre de valeur de tableau.',
 'broadcast_to':'Répète logiquement les valeurs selon les dimensions compatibles ; la vue retournée est en lecture seule.',
 'broadcast_shapes':'Calcule une forme commune sans allouer le contenu des tableaux.', 'can_cast':'Teste une conversion de type selon la règle de conversion active.',
 'result_type':'Détermine le type commun choisi par les règles de promotion.', 'common_type':'Choisit un type numérique commun capable de recevoir plusieurs tableaux.',
 'lexsort':'Trie des indices avec la dernière clé en priorité.', 'unique_counts':'Aligne les valeurs uniques avec leurs effectifs.',
 'split':'Découpe en parties égales lorsqu’il reçoit un nombre entier de sections.', 'array_split':'Tolère des tailles de sections qui diffèrent d’une unité.',
 'argsort':'Donne les indices du tri, pas les valeurs réordonnées.', 'argpartition':'Place l’indice du pivot et sépare les deux côtés sans trier intégralement.',
 'digitize':'Retourne l’indice de l’intervalle dans lequel tombe chaque valeur.', 'nan_to_num':'Remplace NaN et les infinis par des valeurs finies selon des règles explicites.',
 'average':'Calcule la moyenne avec poids éventuels, contrairement à mean.', 'ptp':'Mesure l’amplitude maximale moins minimale.',
 'modf':'Sépare les parties fractionnaire et entière avec le signe de l’entrée.', 'frexp':'Exprime chaque flottant comme mantisse multipliée par une puissance de deux.',
 'ldexp':'Reconstruit mantisse fois deux à la puissance fournie.', 'spacing':'Mesure l’écart au flottant représentable voisin.', 'nextafter':'Avance d’une représentation flottante en direction de la deuxième valeur.',
 'fmax':'Maximum élément par élément, avec préférence à l’argument non NaN lorsqu’il existe.', 'fmin':'Minimum élément par élément, avec préférence à l’argument non NaN lorsqu’il existe.',
 'floor_divide':'Divise et arrondit le quotient vers moins l’infini.', 'fmod':'Reste dont le signe suit le dividende, contrairement à remainder.',
 'unwrap':'Corrige les grands sauts de phase en ajoutant ou retirant un multiple de la période.', 'heaviside':'Test échelon dont la valeur au point zéro est fournie à part.',
 'logaddexp':'Calcule le log de la somme des exponentielles sans former les exponentielles brutes.',
 'logaddexp2':'Même formule à base deux, utile pour des logarithmes binaires.', 'bitwise_count':'Compte les bits à un dans la valeur absolue de chaque entier.',
 'packbits':'Emballe les bits en octets, avec bourrage du dernier octet.', 'unpackbits':'Ouvre les octets en suites de bits.',
 'frombuffer':'Interprète des octets selon l’ordre et la taille du type demandé, sans parser un texte.', 'fromiter':'Consomme un itérateur pour construire un tableau unidimensionnel de type connu.',
 'full_like':'Reprend la forme et le type du modèle, en convertissant la valeur de remplissage.', 'meshgrid':'Produit des tableaux de coordonnées répliquées à partir d’axes discrets.',
 'triu':'Conserve la partie triangulaire supérieure avec seuil de diagonale réglable.', 'tril':'Conserve la partie triangulaire inférieure avec seuil de diagonale réglable.',
 'einsum':'Expose indices contractés et indices gardés par une notation explicite.', 'einsum_path':'Construit un ordre de contractions compatible avec une somme d’Einstein.',
 'kron':'Remplace chaque scalaire du premier tableau par un bloc proportionnel au second.', 'vecdot':'Conjugue le premier vecteur avant le produit scalaire le long de l’axe choisi.',
 'vdot':'Aplatit les deux entrées et conjugue la première avant de sommer les produits.', 'tensordot':'Contracte les axes indiqués et juxtapose les axes restant libres.',
 'slogdet':'Donne le signe et le logarithme du module du déterminant plutôt que le produit direct.', 'pinv':'Généralise l’inverse via les valeurs singulières, même pour une matrice rectangulaire.',
 'lstsq':'Approche la réponse dans un système non carré au sens des moindres carrés.', 'cond':'Mesure l’amplification possible sous la norme choisie.',
 'qr':'Décompose en une base orthonormée et un facteur triangulaire.', 'cholesky':'Décompose une matrice définie positive en un facteur triangulaire et son adjoint.',
 'svd':'Renvoie des directions orthogonales et des valeurs singulières non négatives.', 'matrix_rank':'Compte les valeurs singulières au-dessus de la tolérance retenue.',
 'eigh':'Tire parti de la symétrie hermitienne pour trouver valeurs et vecteurs propres.', 'multi_dot':'Choisit un parenthésage du produit matriciel pour limiter les opérations.',
 'rfft':'Exploite l’entrée réelle pour retourner seulement la moitié non redondante des fréquences.', 'hfft':'Le signal d’entrée hermitien produit un spectre réel.',
 'fftshift':'Réordonne les blocs pour centrer la fréquence nulle.', 'fftfreq':'Donne les fréquences signées associées à chacun des indices de la transformée.',
}
# La variante NaN, la variante à plusieurs axes ou l’alias historique ne créent
# pas une autre notion si le même exemple suffirait à l’expliquer.
saute=set('ndim size shape flipud fliplr rollaxis resize ascontiguousarray asfortranarray inner outer matmul matvec vecmat convolve correlate sort_complex isneginf isposinf iscomplex real imag conj logaddexp2 around rint trunc ceil floor fix nanargmax nanargmin nansum nancumprod nanprod nanmean nanmedian nanstd nanvar nanquantile nanpercentile percentile amax amin max min nanmax nanmin diff ediff1d gradient cov corrcoef quantile trapezoid average prod mean median std var sign positive negative gcd lcm reciprocal linspace arange zeros_like ones_like identity diagflat tri matrix_norm vector_norm norm matrix_power tensorinv eigvals eigvalsh svdvals ifft2 rfft2 irfft2 fftn ifftn rfftn irfftn ifftshift rfftfreq'.split())
vus=set()
for rubric,names,argTable in numpy_cas:
    mod=np.linalg if rubric=='Outils d’algèbre linéaire' else np.fft if rubric=='Transformées discrètes' else np
    for name in names.split():
        if name in saute or name in vus or not hasattr(mod,name):continue
        defaultg=(A2,1) if name.startswith('nan') else (A1,1) if rubric in ('Indice et sélection','Réductions vectorisées') else (A1,) if rubric in ('Axe, pas et ordre','Rendre des tableaux composés') else (A0,A1) if name.startswith('bitwise') or name=='multiply' else (pts,)
        raw=argTable.get(name,defaultg)
        kw={'sep':','} if name=='fromstring' else {}
        f=getattr(mod,name)
        try:
            with warnings.catch_warnings(),np.errstate(all='ignore'):
                warnings.simplefilter('ignore')
                z=f(*raw,**kw)
        except (ValueError,TypeError,RuntimeError,ArithmeticError):continue
        if name=='einsum_path':z=z[0][1:]
        if isinstance(z,tuple) and len(z)==4 and name in ('unique','unique_counts'):z=list(z)
        if name=='fromiter':raw=(A3.tolist(),float,9)
        if name=='fromfunction':raw=('fonction (i,j) ↦ 2i−j',raw[1])
        raw=tuple(x.__name__ if inspect.isfunction(x) or inspect.isclass(x) else x for x in raw)
        if name in ('allclose','array_equal','array_equiv') and not z: pass # contre-exemple utile
        if name not in ops_fr and name in ('tensordot','apply_along_axis'):continue
        ds=ops_fr.get(name, f'Observe le résultat de {name} sur les entrées de l’éprouvette, comparées à la sortie calculée.')
        call=f'{name}({", ".join(phrase(obj(p),58) for p in raw)}{", sep=virgule" if kw else ""})'
        add_fiche(mod.__name__,name,ds,call,(raw,z),rubric,'fonction',source_numpy+mod.__name__+'.'+name+'.html')
        vus.add(name)

(R/'prog.brut.json').write_text('[\n'+',\n'.join('  '+json.dumps(f,ensure_ascii=False,allow_nan=False,separators=(',',':')) for f in fiches)+'\n]\n',encoding='utf8')
print('Programmation:',len(fiches))
