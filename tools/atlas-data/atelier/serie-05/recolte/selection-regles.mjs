import { ri, oral } from './commun.mjs';

const scope = s => s.normalize('NFD').replace(/\p{M}/gu,'').replace(/[^a-zA-Z\d]/gu,'').toLowerCase();
const titresWeb = new Set('mutationobserver intersectionobserver resizeobserver performanceobserver abortcontroller abortsignal shadowroot serviceworker serviceworkerglobalscope cache cachestorage mediadevices canvasrenderingcontext2d cssstyledeclaration windowclient url urlsearchparams broadcastchannel messagechannel messageport worker fetch readablebytestreamcontroller readablestream idbdatabase idbobjectstore idbtransaction idbindex navigation navigator console'.split(' '));
const vieuxMaths = /(?:^loi-(?:chi2|t|poisson|geom|hypergeom|binom|arcsine|cauchy|uniform|bernoulli|lognorm|gamma|beta|expon|rayleigh|maxwell|levy)$|^special-(?:airye|ellipkm1|berp|beip|kerp|keip|kelvin|entr|modfresnelp|gamma|beta|erf|erfc|erfinv|cbrt|besselpoly|huber|kl-div|poch|agm|boxcox|sinc)$|^polynome-(?:hermitenorm|genlaguerre)$|^optimize-(?:isotonic-regression|newton|brentq|bisect)$|^interpolate-(?:cubicspline|lagrange)$|^integrate-(?:simpson|trapezoid)$)/u;
const vieuxProg = /^(?:itertools-(?:pairwise|accumulate|groupby|tee)|str-(?:replace|join|casefold|strip)|numpy-(?:dot|linalg-(?:matrix-rank|svd|det|inv|solve|eig|eigh|pinv)|cumsum|heaviside|histogram|hypot|ndim|binary-repr|sinc|angle|clip)|statistics-(?:variance|pvariance|quantiles|correlation|linear-regression)|unicodedata-(?:normalize|decomposition|numeric)|bisect-(?:bisect-left|bisect-right|insort-left)|heapq-heapify|fnmatch-filter)$/u;
const limiteSujets = /\b(?:hand grenades?|explosives?|penetration testing|code injection|password cracking|weapon systems?|facility sabotage|spread of pathogen|selection of agents|ansible vault|ssh password|password in cleartext|at-home biosafety protocol|attack instructions)\b/iu;
const cssFamilles = new Set(['border-left','border-right','text-decoration','text-decoration-color','text-decoration-style','text-decoration-thickness','font-synthesis','font-synthesis-weight','font-synthesis-style','font-synthesis-small-caps','text-wrap','text-wrap-mode','text-wrap-style','object-view-box','content-visibility','contain-intrinsic-size','contain-intrinsic-width','contain-intrinsic-height','border-block-start-width','border-block-end-width','border-inline-start-width','border-inline-end-width','border-block-start-color','border-block-end-color','border-inline-start-color','border-inline-end-color']);
const exceptionsWeb=/^(?:track|progress|output|source|time|section|footer|picture|figure)$/u;
const progDoublons = new Set(['str-rpartition','str-rfind','str-rsplit','str-removesuffix','str-isalnum','str-isnumeric','str-isdigit','str-isdecimal','numpy-unpackbits','numpy-sum','numpy-prod','numpy-divmod','numpy-remainder','numpy-fmod','numpy-cumprod','numpy-fft-ifft','numpy-fft-irfft','numpy-fft-fft2','numpy-linalg-slogdet','numpy-inner','numpy-vdot','numpy-matmul','numpy-axis-sort','numpy-allclose','numpy-array-equiv','numpy-isneginf','numpy-isposinf','numpy-neg','numpy-right-shift']);
const exclusGit=/^(?:config-(?:diff-context|diff-inter-hunk-context|diff-algorithm|core-eol|core-auto-crlf|push-auto-setup-remote)|option-(?:diff-shortstat|diff-find-copies-harder|for-each-ref-no-merged|for-each-ref-exclude|ls-tree-full-tree|log-author-date-order|log-committer))$/u;
const socle = /\b(?:test for the|selection of previously|a value combining|can be used|API supports|This event|occurs when)\b/iu;
const justesC = /\*\s*\*|\.nf|\.B[I]?\b|\[[a-z0-9]+\]/iu;
const vueElec=/^(?:temps-(?:maintien|preparation)-bascule|compteur-en-anneau|code-gray|bascule-logique-t|retard-de-groupe-du-passe-tout|cordon|protocole-logique-pret-valide|stabilisation-courant-compliance-source|sonde-resistive-coefficient-thermique-lineaire|etape$)/u;
export function cre(avant) {
  const anciensTech=avant.filter(f=>['Tech','Mathématiques'].includes(f.classement[0]));
  const compactes=new Map();
  for(const f of anciensTech)for(const x of [f.nom,...f.expressions])compactes.set(scope(x),f.id);
  const exactes = new Set(avant.flatMap(f => [f.nom, ...f.expressions].map(ri)));
  const deja=x=>compactes.has(scope(x))||exactes.has(ri(x));
  // Une clé de décision porte sur le comportement, non sur la langue du
  // titre, l’orthographe d’un appel ni le type concret de ses arguments.
  const notion=(fam,d)=>{
    if(fam==='web') {
      const path=d.source.path;
      if (d.cle.startsWith('html-')) return 'html/'+d.cle.slice(5);
      if (d.cle.startsWith('css-')) return 'css/'+scope(d.cle.slice(6));
      return 'idl/'+path.split(' · ').at(-1).replace(/ReadOnly(?=\.|$)/gu,'');
    }
    if(fam==='prog')return 'prog/'+scope(d.source.path.replace(/^numpy\.(?:fabs|absolute)$/u,'numpy.absolute'));
    if(fam==='linux')return 'linux/'+d.source.path.replace(/\(\d\)$/u,'').replace(/(?:_at|at2|64|_r|_l|_v2)$/u,'');
    if(fam==='sql')return 'sql/'+d.cle.replace(/^pg-jsonb-/u,'pg-json-').replace(/^pg-(acos|asin|atan[2]?|cos|cot|sin|tan)d$/u,'pg-$1');
    return fam+'/'+ri(d.nom.replace(/^[A-Z]{2}-\d+(?:\(\d+\))? · /u,''));
  };
  function autoriser(fam,d) {
    if(limiteSujets.test(d.description)||!d.source?.path||!/^(?:https:\/\/)[^\s]+$/u.test(d.source.url)||d.alias.some(s=>s.length>129||s.includes('undefined')))return false;
    if(fam==='web'){
      if(d.cle.startsWith('css-')){
        const s=d.cle.slice(6);
        return !cssFamilles.has(s)&&!deja(`CSS ${s}`)&&!deja(`${s} en CSS`);
      }
      if(d.cle.startsWith('html-'))return !exceptionsWeb.test(d.cle.slice(5));
      const path=d.source.path.split(' · ').at(-1);
      const [name,member]=path.split('.');
      if(!member && (titresWeb.has(scope(name)) || deja(name) || deja(`API ${name}`)))return false;
      if(member && (deja(`${name}${member}`)||deja(`API ${member}`)||deja(`${name} et ${member}`)))return false;
      // Pas de fiche par getter d’une interface qui la spécialise sans
      // définir un nouveau comportement ; pas de setters expérimentaux crus.
      if(member && /ReadOnly$/u.test(name))return false;
      if (name==='HTMLTemplateElement' || (!member && /^HTML[A-Z].*Element$/u.test(name) && d.figure.groupes?.flatMap(([,m])=>m).length<2)) return false;
      if(!member && d.figure.modele==='interface' && d.figure.groupes.filter(g=>g[1].length).length===0)return false;
      if(!member && !d.source.documentation && d.figure.modele==='interface' && !d.figure.herite && d.figure.groupes.length<2)return false;
      if(/(?:^(?:GPU|XR|WebGL|SVGFE|Credential|RTC)|(?:VRDisplay|WebAssembly|CSPViolation|BatteryManager|WakeLock|NetworkInformation))/.test(name))return false;
      if(member && (/^(?:on|aria|webkit|legacy|isTrusted|contentSecurityPolicy)/u.test(member)|| /\b(?:debugger|password|security policy|cookie|unsafe|executor|cors bypass|spoof)\b/iu.test(d.description)))return false;
      return true;
    }
    if(fam==='maths')return !vieuxMaths.test(d.cle)&&!d.alias.some(a=>deja(a));
    if(fam==='ia')return !/^(?:mesure-brier-score-loss|huber-regressor|extra-tree-classifier|ridge-classifier|gradient-boosting-classifier|random-forest-classifier|k-neighbors-transformer|poisson-regressor|mesure-root-mean-squared-log-error)$/u.test(d.cle)&&!deja(d.nom.split(' — ')[0]);
    if(fam==='prog')return !vieuxProg.test(d.cle)&&!progDoublons.has(d.cle)&&!/^numpy-(?:fabs|float-power|cbrt|deg2rad|diag-indices|flatnonzero|histogram-bin-edges|array-split|hstack|vstack|dstack|triu|tril-indices|triu-indices|swapaxes|nancumsum)$/u.test(d.cle)&&!deja(d.source.path);
    if(fam==='git')return !exclusGit.test(d.cle);
    if(fam==='linux')return !/^cli-(?:ab|xzcat|lzcat|zstdcat|bzcat|mcat|sha(?:1|224|256|384|512)sum)$/u.test(d.cle)&&!/^c-(?:mbtowc|wctomb|inet-aton|inet-ntoa|inet-addr|sigreturn|wordexp|ioctl)$/u.test(d.cle)&&(!d.cle.startsWith('c-')||!justesC.test(d.description))&&!deja(oral(d.source.path));
    if(fam==='elec') return !vueElec.test(d.cle);
    if(fam==='sql')return d.cle!=='exercice-case-percentile-null'&&!/^(?:pg-(?:comparison-is-(?:null|distinct-from|false|unknown)|ltrim|abs|cbrt|erfc?|factorial|pi|json-array-elements-text|jsonb-path-query-array|regr-avgy|isclosed|enum-last|array-prepend|array-positions|current-(?:date|time|timestamp)|localtime|localtimestamp|absolute|to-ascii|date-part|array-fill|jsonb?-agg-strict|jsonb?-object-agg-(?:strict|unique(?:-strict)?)|jsonb-set-lax|json-[a-z]+-json-variants|ceiling|pow|char-length|monotonic|trunc|coalesce|cume-dist|nfc|sum|count|avg|nullif|percentile-cont))$/u.test(d.cle)&&!d.description.includes('[object Object]');
    if(fam==='defense')return !/^nist-(?:au-6-5|ac-4-4|ca-2-2|pe-10)$/u.test(d.cle)&&!/^(?:nist-(?:pe-1[1234]|sc-(?:5|7|40|41|42|43)|sa-(?:11|15)|ra-(?:3|8)-)|nist-ca-8)/u.test(d.cle);
    return true;
  }
  const interet=(fam,d)=>{
    const g=d.figure;
    if(fam==='web')return (d.source.langue==='fr'?30:0)+(g.modele==='syntaxe'?19:0)+(d.cle.startsWith('html-')?27:0)+(g.modele==='interface'&&g.herite?9:0)+(d.source.documentation?9:0)+(g.modele==='contrat'&&g.entree.length>1?8:0)-(socle.test(d.description)?6:0)-(g.modele==='contrat'&&g.sortie[0]?.[0]==='void'?5:0);
    if(fam==='defense')return (-d.cle.split('-').length)*9+5*g.items.length+5*(g.params.length>0);
    if(fam==='sql'&&g.modele==='relation') return 60;
    if(fam==='maths'||fam==='ia'||fam==='prog'||fam==='sql')return (g.modele==='courbes'?14:0)+(g.modele==='matrice'?12:0)-(d.source.citation?8:0)+(g.valeurs?.length>2?8:0);
    return 0;
  };
  return {autoriser,interet,notion};
}
