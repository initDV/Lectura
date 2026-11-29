"""Mesures et tracés reproductibles sur données fictives, avec SciPy 1.15.3 / NumPy 2.2.6."""
from math import isfinite
from pathlib import Path
import inspect, json, os, re, warnings
import numpy as np
from scipy import special, stats, optimize, signal, integrate, interpolate, ndimage
from scipy import __version__ as scipy_version

D = Path(os.environ.get('LECTURA_FONDS','/tmp/lectura-fonds-atlas'))
R = Path(os.environ.get('LECTURA_RECOLTE',str(D/'recolte')))
assert scipy_version=='1.15.3' and np.__version__=='2.2.6'


def pack(name, rows):
    (R/f'{name}.brut.json').write_text('[\n'+',\n'.join('  '+json.dumps(f,ensure_ascii=False,allow_nan=False,separators=(',',':')) for f in rows)+'\n]\n',encoding='utf8')


def api_source(module, key, version='1.15.3'):
    return {'ref':('SciPy '+version if module.startswith('scipy.') else 'NumPy 2.2.6'),
            'url':(f'https://docs.scipy.org/doc/scipy-{version}/reference/generated/{module}.{key}.html' if module.startswith('scipy.') else f'https://numpy.org/doc/2.2/reference/generated/{module}.{key}.html'),
            'path':f'{module}.{key}'}


def num(v):
    if not isfinite(float(v)):
        return None
    z=float(f'{float(v):.7g}')
    return 0 if z == 0 else z


def compact(A):
    if isinstance(A,np.generic) or isinstance(A,np.ndarray) and A.ndim==0:
        A=A.item()
    if isinstance(A,(np.ndarray,list,tuple)):
        return [compact(v) for v in A]
    if isinstance(A,complex):
        return f'{num(A.real)}{num(A.imag):+g}j'
    if isinstance(A,float):
        return num(A)
    if isinstance(A,(int,bool,str)) or A is None:
        return A
    return str(A)[:64]


def flat(A):
    if isinstance(A,(list,tuple)):
        return [v for a in A for v in flat(a)]
    return [A]


# Une loi = une fiche : densité/masse + quantile. Ne décline pas une fiche
# en CDF/PDF/PPF ni en `loc` ou `scale`, qui sont des réglages de la même loi.
lois_fr = '''
alpha|alpha|Famille continue sur x positif dont la fonction de répartition est liée à une loi normale tronquée.
anglit|anglit|Densité proportionnelle à cos(2x) sur un intervalle borné centré.
arcsine|de l’arcsinus|Densité élevée près des deux bords de l’intervalle unité.
argus|ARGUS|Famille positive bornée, pour des formes de spectre proches d’une extrémité.
bradford|de Bradford|Densité décroissante sur l’intervalle unité, contrôlée par un paramètre de forme positif.
burr|de Burr type III|Loi sur x positif paramétrée par les deux exposants de la fonction de répartition.
burr12|de Burr type XII|Survie de la forme (1 + xᶜ)⁻ᵈ pour deux formes positives.
chi|du khi|Longueur d’un vecteur de normales centrées réduites indépendantes.
chi2|du khi carré|Somme des carrés de normales centrées réduites indépendantes.
crystalball|Crystal Ball|Un cœur gaussien se raccorde à une queue de type puissance.
dgamma|gamma symétrique|Le signe indépendant et équiprobable symétrise une variable gamma.
exponnorm|gaussienne modifiée exponentiellement|Somme d’une variable gaussienne et d’une exponentielle indépendante.
exponweib|de Weibull exponentiée|Puissance d’une fonction de répartition de Weibull standard.
exponpow|exponentielle de puissance|Modèle positif dont le risque augmente avec x de façon exponentielle en xᵇ.
f|de Fisher Snedecor|Rapport de deux variables de khi carré indépendantes, chacune divisée par ses degrés de liberté.
fisk|log logistique de Fisk|L’exponentielle d’une variable logistique donne une loi log-logistique.
foldcauchy|de Cauchy repliée|Valeur absolue d’une variable de Cauchy éventuellement décentrée.
foldnorm|normale repliée|Valeur absolue d’une variable normale éventuellement décentrée.
gausshyper|gauss hypergéométrique|Loi bornée dont la densité ajoute un facteur de puissance à une forme bêta.
genexpon|exponentielle généralisée|Risque instantané de la forme a + b(1 − exp(−cx)) sur les x positifs.
genextreme|des valeurs extrêmes généralisée|Le signe du paramètre de forme précise la présence et le côté d’une borne finie, selon la convention SciPy.
gengamma|gamma généralisée|La puissance c du point x intervient dans le facteur exp(−xᶜ) appliqué à une densité positive.
genhalflogistic|demi logistique généralisée|Famille positive dérivée de la demi-logistique dont le support dépend de la forme.
genhyperbolic|hyperbolique généralisée|Famille à queues exponentielles contrôlées par des paramètres de forme et d’asymétrie.
geninvgauss|inverse gaussienne généralisée|Sur x positif, la densité comporte à la fois x et son inverse dans un facteur exponentiel.
gennorm|normale généralisée|Modifie la puissance de la distance à zéro ; à puissance 2, la forme est gaussienne.
genpareto|de Pareto généralisée|Modèle des excès au-dessus d’un seuil ; sa forme indique le type de queue.
gibrat|de Gibrat|Loi log-normale standard de paramètre d’écart logarithmique égal à un.
gompertz|de Gompertz|Le risque instantané est proportionnel à l’exponentielle de x.
gumbel_r|de Gumbel maximale|Modèle asymétrique obtenu comme limite de maxima dans certains cas.
halfcauchy|demi Cauchy|Repliement d’une Cauchy centrée autour de zéro.
halfgennorm|demi normale généralisée|La valeur absolue d’une normale généralisée centrée conserve le paramètre de forme.
halflogistic|demi logistique|Repliement d’une logistique centrée ; la masse est portée par les x positifs.
halfnorm|demi normale|Valeur absolue d’une normale centrée.
hypsecant|de la sécante hyperbolique|Densité symétrique proportionnelle à l’inverse de cosh(x).
invgamma|gamma inverse|L’inverse d’une variable gamma suit cette famille positive.
invgauss|gaussienne inverse|Famille continue positive pouvant décrire un temps de premier passage.
invweibull|de Fréchet inversant Weibull|L’inverse d’une variable de Weibull de minimum donne une famille de valeurs extrêmes.
johnsonsb|Johnson SB bornée|Une transformation logit du point dans l’intervalle donne une variable normale après mise à l’échelle.
johnsonsu|Johnson SU non bornée|Une transformation arcsinh conduit à une gaussienne après translation et mise à l’échelle.
kappa3|kappa à trois paramètres|Famille positive dont le comportement de queue est commandé par le paramètre de forme.
kappa4|kappa à quatre paramètres|Famille définie à partir d’une fonction quantile à deux paramètres de forme.
ksone|de Kolmogorov Smirnov unilatérale|Écart dirigé entre une fonction de répartition empirique et la fonction théorique sous le modèle de référence.
kstwo|de Kolmogorov Smirnov bilatérale finie|Distribution de l’écart absolu maximal pour un échantillon de taille fixée.
kstwobign|limite de Kolmogorov|Distribution limite de la statistique bilatérale, multipliée par la racine de la taille d’échantillon.
laplace|de Laplace|Deux demi-exponentielles jointes au centre composent une densité symétrique.
laplace_asymmetric|de Laplace asymétrique|Les taux exponentiels de part et d’autre de zéro peuvent différer.
levy|de Lévy|Famille stable asymétrique de paramètre de stabilité égal à un demi.
levy_stable|stable de Lévy|Généralise la stabilité par somme de variables indépendantes, avec une forme et une asymétrie.
loggamma|log gamma|Le logarithme naturel d’une variable gamma a ce support sur toute la droite réelle.
loglaplace|log Laplace|L’exponentielle d’une variable de Laplace donne des queues de type puissance.
logistic|logistique|La fonction de répartition est 1/(1+exp(−x)) dans la version standard.
lognorm|log normale|Le logarithme est normal ; les réalisations sont positives.
loguniform|log uniforme|L’échelle logarithmique répartit la masse uniformément entre les extrémités transformées.
lomax|de Lomax|Une loi de Pareto de type II, avec support commençant à zéro.
maxwell|de Maxwell|Norme d’un vecteur de trois normales indépendantes centrées réduites.
mielke|bêta kappa de Mielke|Famille positive à deux paramètres de forme, à distinguer de la bêta bornée.
moyal|de Moyal|Densité asymétrique avec une longue queue à droite.
nakagami|de Nakagami|Famille de l’amplitude positive, dont le carré a une forme gamma.
ncf|de Fisher non centrale|Au numérateur du rapport de deux khi carrés normalisés, le khi carré est non central.
nct|de Student non centrale|Le numérateur normal est décalé avant de diviser par une racine de khi carré normalisé.
ncx2|du khi carré non central|Somme de carrés où les normales ont des moyennes éventuellement non nulles.
norminvgauss|normale inverse gaussienne|Mélange gaussien dont le paramètre de variance est inverse-gaussien.
pearson3|de Pearson type III|Une transformation affine d’une gamma permet un contrôle de l’asymétrie.
powerlaw|de puissance bornée|Sur [0,1], la fonction de répartition vaut x élevé à une puissance positive.
powerlognorm|du premier événement lognormal|Dans le modèle de puissance, la survie log-normale est élevée à un exposant.
powernorm|du premier événement normal|Dans le modèle de puissance, la survie gaussienne est élevée à un exposant.
rayleigh|de Rayleigh|Norme de deux coordonnées normales centrées indépendantes.
rdist|bilatérale R|Densité proportionnelle à (1 − x²)^(c/2 − 1) entre −1 et 1.
rel_breitwigner|de Breit Wigner relativiste|La densité positive dépend du carré de la différence des carrés de x et d’un paramètre de résonance.
rice|de Rice|Norme de deux composantes gaussiennes lorsque le vecteur des moyennes peut être non nul.
recipinvgauss|réciproque inverse gaussienne|L’inverse d’une variable gaussienne inverse change le poids des petites et grandes valeurs.
semicircular|du demi cercle|La densité standard dessine un demi-cercle sur [−1,1].
skewcauchy|de Cauchy asymétrique|Étire différemment les moitiés gauche et droite de la densité de Cauchy.
skewnorm|normale asymétrique|Multiplie la densité normale par une fonction de répartition normale inclinée.
studentized_range|de l’étendue studentisée|Étendue divisée par une estimation indépendante de l’écart type dans le modèle normal.
t|de Student|Un quotient normal sur racine d’un khi carré normalisé, à queues plus épaisses qu’une normale.
trapezoid|trapézoïdale|Le plateau et les deux rampes de densité ont des positions réglables dans un intervalle borné.
triang|triangulaire|La densité monte jusqu’au mode puis redescend linéairement.
truncexpon|exponentielle tronquée|Une exponentielle conditionnée sur un intervalle borné est renormalisée.
truncnorm|normale tronquée|Une normale conditionnée entre deux bornes est renormalisée ; les bornes SciPy sont standardisées.
truncpareto|de Pareto tronquée|La masse d’une Pareto est conditionnée à rester dans un intervalle borné.
truncweibull_min|de Weibull tronquée|La densité est renormalisée lorsque seules les valeurs entre deux bornes sont retenues.
tukeylambda|de Tukey lambda|Le paramètre lambda varie la forme via une formule explicite de quantile.
uniform|uniforme continue|Densité constante entre deux bornes.
vonmises|circulaire de von Mises|Densité angulaire proportionnelle à exp(κ cosθ) ; κ contrôle la concentration.
wald|de Wald standard|Cas de la gaussienne inverse avec paramètre de forme égal à un dans SciPy.
weibull_min|de Weibull pour minima|Une puissance d’une variable positive devient exponentielle après standardisation.
wrapcauchy|de Cauchy enroulée|Un angle modulo un tour forme une densité périodique.
bernoulli|de Bernoulli|Deux issues : 1 avec probabilité p et 0 avec probabilité 1−p.
betabinom|bêta binomiale|Mélange de lois binomiales où la probabilité du succès suit une bêta.
betanbinom|bêta binomiale négative|Une loi bêta mélange les probabilités de succès d’une binomiale négative.
binom|binomiale|Nombre de succès dans un nombre fixé d’essais de Bernoulli indépendants et de même p.
boltzmann|de Boltzmann discrète|Les poids décroissent géométriquement sur un nombre fini d’états entiers.
dlaplace|de Laplace discrète|Deux queues exponentielles symétriques réparties sur les entiers.
geom|géométrique|Rang du premier succès dans des essais de Bernoulli indépendants.
hypergeom|hypergéométrique|Nombre de succès parmi des tirages en population finie, sans remise.
logser|logarithmique discrète|Masse du point k proportionnelle à pᵏ/k pour k positif.
nbinom|binomiale négative|Nombre d’échecs avant le succès de rang donné selon la convention SciPy.
nchypergeom_fisher|hypergéométrique non centrale de Fisher|Conditionne le total de deux comptages binomiaux à probabilités éventuellement différentes.
nchypergeom_wallenius|hypergéométrique non centrale de Wallenius|Tirages séquentiels sans remise avec des poids différents entre les groupes.
nhypergeom|hypergéométrique négative|Sans remise, nombre de succès avant d’atteindre le nombre d’échecs fixé.
planck|de Planck discrète|Poids exponentiels normalisés sur les entiers non négatifs.
poisson|de Poisson|Le paramètre vaut à la fois moyenne et variance du nombre d’événements.
poisson_binom|Poisson binomiale|Somme de Bernoulli indépendantes dont les probabilités peuvent différer.
randint|uniforme discrète|Masse constante sur les entiers de la borne basse incluse à la haute exclue.
skellam|de Skellam|Différence de deux comptages de Poisson indépendants.
yulesimon|de Yule Simon|Probabilité discrète à décroissance de type puissance sur les entiers positifs.
zipf|de Zipf|Sur les entiers positifs, la probabilité du rang k est proportionnelle à k⁻ᵃ.
zipfian|de Zipf à support fini|Même pondération de rang en puissance, mais normalisée sur un ensemble fini.
'''
# Petit ensemble écarté ici lorsque la planche antérieure explique déjà la même loi,
# ou lorsque les courbes ne différeraient que par réflexion, translation ou échelle.
exclus_loi=set('w gibrat wald arcsine uniform binom poisson bernoulli norm gamma beta expon exponweib pareto lognorm loguniform kstwobign halfnorm halfcauchy halfgennorm halflogistic genhalflogistic foldcauchy dgamma randint planck fisk wrapcauchy kstwo zipfian gumbel_l weibull_max lev y'.split())
parametres = {'alpha':(2.4,),'argus':(1.9,),'bradford':(2.2,),'burr':(2.5,1.2),'burr12':(2.3,1.3),'crystalball':(1.5,3.25),
              'dgamma':(1.55,),'exponnorm':(.81,),'genexpon':(.35,1.45,1.3),'genextreme':(-.26,),'gengamma':(1.65,-1.28),
              'genhyperbolic':(.7,2.2,1.21),'geninvgauss':(-1.3,1.7),'genpareto':(.44,),'gausshyper':(2,3,.85,-.6),
              'f':(7,13),'foldnorm':(1.72,),'gompertz':(.53,),'invgauss':(.78,),'johnsonsb':(.68,1.23),'johnsonsu':(-.87,1.23),
              'kappa3':(2.35,),'kappa4':(.31,.73),'ksone':(12,), 'kstwo':(14,),'laplace_asymmetric':(2.15,),
              'levy_stable':(1.32,.46),'loglaplace':(2.55,),'lomax':(1.53,),'mielke':(2.63,3.13),'nal':(), 'nakagami':(1.52,),
              'ncf':(5,11,2.34),'nct':(6,1.13),'ncx2':(6,3.4),'norminvgauss':(2.6,1.07),'pearson3':(1.25,),
              'powerlaw':(.57,),'powerlognorm':(1.44,.82),'powernorm':(2.35,),'rel_breitwigner':(3.2,),'rice':(2.25,),
              'skewcauchy':(.42,),'skewnorm':(3.4,),'studentized_range':(4,17),'trapezoid':(.23,.7),
              'triang':(.31,),'truncnorm':(-1.26,2.45),'truncpareto':(1.5,4.15),'truncweibull_min':(1.15,.42,2.22),
              'tukeylambda':(-.17,),'vonmises':(1.46,),'weibull_min':(2.28,),'boltzmann':(.31,11),'betabinom':(12,2.4,3.6),
              'betanbinom':(4,5.5,2.8),'hypergeom':(24,7,8),'logser':(.61,),'nbinom':(5,.57),'geom':(.37,),
              'nchypergeom_fisher':(25,11,9,2.5),'nchypergeom_wallenius':(25,11,9,2.5),'nhypergeom':(24,7,5),
              'poisson_binom':([.17,.5,.39,.8,.41,.02],),'skellam':(4.7,2.8),'yulesimon':(1.6,),'zipf':(2.4,)}
maths=[]
vus=set()
for ligne in lois_fr.strip().splitlines():
    name,fr,explication=ligne.split('|'); name=name.strip()
    if name in exclus_loi or name in vus or not hasattr(stats,name):
        continue
    vus.add(name)
    law=getattr(stats,name)
    discrete=isinstance(law,stats.rv_discrete) or name=='poisson_binom'
    param=parametres.get(name, tuple(2.3 for i in range(law.numargs)))
    try:
        loi=law(*param)
        lo,hi = loi.ppf(.008 if not discrete else .002), loi.ppf(.992)
        if not (isfinite(lo) and isfinite(hi) and hi>lo): continue
        if discrete:
            xs=np.arange(int(lo),min(int(hi),int(lo)+19)+1,dtype=float)
            ys=loi.pmf(xs)
        else:
            xs=np.linspace(lo,hi,39); ys=loi.pdf(xs)
        P=loi.ppf([.25,.5,.75]); mediane=P[1]
        if not (np.isfinite(ys).all() and np.isfinite(P).all() and (ys>=0).all() and .0<ys.max()):continue
    except (ValueError,RuntimeError,FloatingPointError,TypeError,AttributeError):
        continue
    qs=', '.join(str(num(v)) for v in P)
    pars='; '.join(f'{k}={v}' for k,v in zip((law.shapes or '').split(', '),param)) if param else 'forme standard'
    mesure='masse' if discrete else 'densité'
    maths.append(dict(cle=f'loi-{name.replace("_","-")}',rubrique='Lois discrètes' if discrete else 'Lois continues',nom=f'Loi {fr}',alias=[f'loi {fr}',f'distribution {fr} en statistique'],
        description=f'{explication} Exemple : {pars}. Quartiles à 25 %, 50 % et 75 % : {qs}. La {mesure} est tracée sur une fenêtre centrale, et non sur tout le support.',
        pied=f'{pars} · médiane {num(mediane)}',source=api_source('scipy.stats',name),
        verification=dict(type='distribution',fonction=name,args=param,quantiles=compact(P)),
        figure=dict(modele='courbes',mode='tiges' if discrete else 'courbe',courbes=[[[num(x),num(y)] for x,y in zip(xs,ys)]],repere=[num(mediane),num((loi.pmf if discrete else loi.pdf)(mediane))],abscisse='x',ordonnee=mesure,labels=[[f'Q₂ = {num(mediane)}',2]])))

# Éliminer d’emblée raccourcis de même famille, ordres fixes, inverses
# redondants et formulations d’une loi déjà représentée par sa densité.
redondant = re.compile(r'^(?:chdtr|bdtr|nbdtr|fdtr|gdtr|pdtr|nctdtr|ncfdtr|kolmogi|kolmogorov|smirnov|stdtr|ncx2|btdtr|ndtri|ndtr$|log_ndtr|logit$|expit$|[jyik][01]e?$|sindg|cosdg|tandg|cotdg|dg2rad|radian|spence$|besselpoly|spherical_[ijky]n|jn$|jn_|yn_|j[nv]e$|yve$|kve$|ive$|hankel[12]e|jv[cp]$|kvp$|l[pq]|it(?:2|[a-z])|ellip[kep]inc$|gamma_inc|gammainc[ci]|betainc[ci]|gammaln$|loggamma$|log1p$|exp2$|exp10$|expm1$|boxcox1p$|inv_boxcox1p|round$)')
varargs={
 'jv':(1,(1.4,),(0.13,14)), 'yv':(1,(1.2,),(.6,14)), 'iv':(1,(.75,),(.1,5)), 'kv':(1,(.9,),(.7,7)),
 'hankel1':(1,(1.35,),(.9,11)), 'hankel2':(1,(1.35,),(.9,11)),
 'polygamma':(1,(2,),(.5,6)), 'psi':(0,(),(.22,6)), 'zeta':(0,(1.35,),(1.1,5)), 'zetac':(0,(),(-3,5)),
 'ellipk':(0,(),(0,.98)),'ellipe':(0,(),(0,1)), 'ellipkm1':(0,(),(0.04,.995)), 'elliprc':(0,(1.25,),(.2,5)),
 'elliprf':(0,(1.3,2.1),(.1,5)), 'elliprd':(0,(1.1,1.8),(.1,5)),'elliprj':(0,(1.5,1.1,1.75),(.05,5)),'elliprg':(0,(1.3,2.7),(.11,5)),
 'ellipj':(0,(.68,),(-4,4)), 'ellipkinc':(0,(.68,),(0,2.5)), 'ellipeinc':(0,(.72,),(0,2.7)),
 'erf':(0,(),(-2.7,2.7)), 'erfc':(0,(),(-2.2,2.4)), 'erfi':(0,(),(-1.7,1.7)), 'erfinv':(0,(),(-.97,.97)),
 'gamma':(0,(),(.3,4.1)), 'digamma':(0,(),(.25,7.7)), 'rgamma':(0,(),(-3.25,4.8)),
 'beta':(0,(1.8,),(.35,5.4)), 'betainc':(2,(2.45,.83),(0,1)), 'gammainc':(1,(2.7,),(0,8)),
 'spence':(0,(),(.08,3.8)), 'expit':(0,(),(-5,5)), 'lambertw':(0,(),(-.35,2.5)),
 'hyp0f1':(1,(1.66,),(-5,3.9)), 'hyp1f1':(2,(1.25,2.8),(-2,3.1)), 'hyp2f1':(3,(1.55,.72,2.3),(-1.5,.92)),
 'hyperu':(2,(1.3,2.5),(.37,5.6)), 'wright_bessel':(2,(.4,1.13),(-2,3.5)),
 'poch':(0,(2.3,),(.1,5.7)), 'xlogy':(0,(1.8,),(-2,3)), 'xlog1py':(1,(1.4,),(-.8,3)), 'entr':(0,(),(.001,1.5)),
 'rel_entr':(0,(.62,),(.001,2.3)), 'kl_div':(0,(.78,),(.001,2.53)), 'huber':(1,(1.1,),(-3.2,3.2)),
 'pseudo_huber':(1,(.83,),(-3.5,3.5)), 'voigt_profile':(0,(.7,.42),(-4,4)),
 'lpmv':(2,(1,3.26),(-.98,.98)), 'mathieu_a':(1,(2,),(-5,5)), 'mathieu_b':(1,(1,),(-5,5)),
 'mathieu_cem':(2,(2,.62),(-80,80)), 'mathieu_sem':(2,(3,1.15),(-70,70)), 'obl_ang1':(3,(1,3,.67),(-.89,.89)),
 'pro_ang1':(3,(1,3,.67),(-.92,.92)), 'obl_cv':(2,(1,2),(0,3)), 'pro_cv':(2,(1,2),(0,3)),
 'kelvin':(0,(),(.05,6.4)), 'modfresnelp':(0,(),(-1.5,2.55)), 'modfresnelm':(0,(),(-1.5,2.55)),
 'expn':(1,(3,),(0.05,4.8)), 'expi':(0,(),(.18,3.4)), 'exp1':(0,(),(.28,4.3)), 'sici':(0,(),(.21,15)),
 'shichi':(0,(),(.38,5)), 'erfcx':(0,(),(-1.25,3.7)), 'dawsn':(0,(),(-3.9,3.9)), 'fresnel':(0,(),(-2.81,2.81)),
 'airy':(0,(),(-5,1.6)), 'airye':(0,(),(0,7.2)), 'wrightomega':(0,(),(-3,3.6)), 'owens_t':(1,(.85,),(-4,4)),
 'logsumexp':(0,(),(-3,3)), 'tklmbda':(0,(-.32,),(-5,5)), 'boxcox':(0,(.35,),(.16,6.2)),
 'agm':(0,(3.4,),(.1,6)), 'agm1':(0,(),(.1,6)), 'tandg':(0,(),(-70,72)),
}
nom_fonctions = dict([('jv','Bessel de première espèce'),('yv','Bessel de seconde espèce'),('iv','Bessel modifiée de première espèce'),('kv','Bessel modifiée de seconde espèce'),('airy','d’Airy'),('ellipj','elliptiques de Jacobi'),('ellipk','intégrale elliptique complète première espèce'),('ellipe','intégrale elliptique complète seconde espèce'),('ellipkinc','intégrale elliptique incomplète première espèce'),('ellipeinc','intégrale elliptique incomplète seconde espèce'),('elliprf','intégrale de Carlson RF'),('elliprd','intégrale de Carlson RD'),('elliprc','intégrale de Carlson RC'),('elliprg','intégrale de Carlson RG'),('elliprj','intégrale de Carlson RJ'),('erf','fonction erreur'),('erfc','complément de la fonction erreur'),('erfi','fonction erreur imaginaire évaluée sur les réels'),('erfinv','inverse de la fonction erreur'),('gamma','gamma d’Euler'),('psi','digamma'),('polygamma','polygamma'),('beta','bêta d’Euler'),('betainc','bêta incomplète régularisée'),('gammainc','gamma incomplète régularisée'),('wright_bessel','Bessel généralisée de Wright'),('hankel1','Hankel de première espèce'),('hankel2','Hankel de seconde espèce'),('hyp0f1','hypergéométrique zéro F un'),('hyp1f1','hypergéométrique confluente de Kummer'),('hyp2f1','hypergéométrique de Gauss'),('hyperu','hypergéométrique confluente de Tricomi'),('lambertw','W de Lambert'),('sici','intégrales sinus et cosinus'),('shichi','intégrales sinus et cosinus hyperboliques'),('fresnel','intégrales de Fresnel'),('dawsn','intégrale de Dawson'),('owens_t','T d’Owen'),('voigt_profile','profil de Voigt'),('zeta','zêta de Hurwitz'),('poch','symbole montant de Pochhammer'),('wrightomega','oméga de Wright'),('boxcox','transformation de Box Cox'),('pseudo_huber','perte pseudo Huber'),('huber','perte de Huber'),('agm','moyenne arithmético géométrique'),('entr','terme élémentaire d’entropie'),('rel_entr','terme élémentaire d’entropie relative'),('kl_div','terme élémentaire de la divergence KL'),('besselpoly','intégrale pondérée de Bessel')])
polys={'chebyc':(3,), 'chebys':(4,), 'chebyt':(4,), 'chebyu':(3,), 'gegenbauer':(3,1.25),'genlaguerre':(4,.74),'hermite':(3,), 'hermitenorm':(4,), 'jacobi':(3,1.2,.35),'laguerre':(4,), 'legendre':(5,), 'sh_chebyt':(5,), 'sh_chebyu':(4,), 'sh_jacobi':(3,1.48,.55),'sh_legendre':(3,)}
nom_poly={'chebyc':'de Tchebychev C', 'chebys':'de Tchebychev S', 'chebyt':'de Tchebychev première espèce','chebyu':'de Tchebychev seconde espèce','gegenbauer':'de Gegenbauer','genlaguerre':'de Laguerre généralisé','hermite':'de Hermite convention physique','hermitenorm':'de Hermite convention probabiliste','jacobi':'de Jacobi','laguerre':'de Laguerre','legendre':'de Legendre'}

def propre(x): return re.sub(r'[^a-z0-9-]','-',x.lower().replace('_','-'))

def targs(f):
    # Les ufuncs présentent leur argumentation mathématique sur la ligne
    # qui suit la signature interne gufunc ; pour Python, inspect suffit.
    try:
        p=list(inspect.signature(f).parameters.values())
        return [a.name for a in p if a.kind not in (a.VAR_POSITIONAL,a.VAR_KEYWORD) and a.default is a.empty]
    except (ValueError,TypeError):
        lines=[s.strip() for s in f.__doc__.splitlines() if s.strip()]
        for ln in lines[1:4]:
            if ln.startswith(f.__name__+'('):
                args=ln.split('(',1)[1].split(')',1)[0].split(',')
                return [a.strip() for a in args[:getattr(f,'nin',0)]]
        return [f'x{i+1}' for i in range(getattr(f,'nin',0))]


def main_plot(name,f,nom,variable,constants,domain,as_poly=False):
    if name in ('digamma','psi') and any(r['cle']=='special-psi' for r in maths):return
    x=np.linspace(*domain,37)
    args=list(constants);args.insert(variable,x)
    with warnings.catch_warnings(), np.errstate(all='ignore'):
        warnings.simplefilter('ignore')
        try:
            y=(f(*constants)(x) if as_poly else f(*args))
        except (ValueError,RuntimeError,TypeError,OverflowError,ZeroDivisionError):return
    tables=[];commentaires=[]
    if not isinstance(y,tuple): y=(y,)
    for i,z in enumerate(y):
        if np.asarray(z).shape!=x.shape: continue
        zn=np.asarray(z)
        if np.iscomplexobj(zn):
            for e,s in ((zn.real,'partie réelle'),(zn.imag,'partie imaginaire')):
                if np.isfinite(e).sum()>=27 and (np.nanmax(e)-np.nanmin(e))>1e-8:
                    tables.append(e);commentaires.append(s)
            continue
        if np.isfinite(zn).sum()>=27 and (np.nanmax(zn)-np.nanmin(zn))>1e-8:
            tables.append(zn);commentaires.append(f'composante {i+1}')
    if not tables: return
    courbes=[[[num(a),num(b)] for a,b in zip(x,T)] for T in tables[:3]]
    vals=np.concatenate([a[np.isfinite(a)] for a in tables[:3]])
    if np.max(np.abs(vals))>1e10 or np.min(np.abs(vals))>1e7:return
    if not any(x1[1] is not None and abs(x1[1])>1e-8 for c in courbes for x1 in c):return
    if as_poly:
        params=','.join(f'{v:g}' for v in constants)
        formule=f'{name}({params})(x)'; rep='x'
        parts=', '.join(str(num(c)) for c in f(*constants).c)
        exp=f'Polynôme {nom_poly[name]} : coefficients décroissants [{parts}]. Le calcul évalue le même polynôme en 37 abscisses, sans modifier le degré.'
        labels=[[f'degré {constants[0]}',0]]
    else:
        tokens=targs(f); dims=len(constants)+1
        rep=re.sub('[^a-zA-Z0-9]','',str(tokens[variable])) if len(tokens)==dims else 'x'
        if not rep:rep='x'
        ar=[str(v) for v in constants];ar.insert(variable,rep)
        formule=f'{name}({", ".join(ar)})'
        exp=f'Le tracé évalue {formule} : seule la variable {rep} change, les autres arguments sont fixés. Sur la fenêtre, les ordonnées échantillonnées vont de {num(vals.min())} à {num(vals.max())}.'
        labels=[[s,i] for i,s in enumerate(commentaires[:3])] if len(courbes)>1 else []
    a0=nom_fonctions.get(name)
    alias = [f'fonction spéciale {name.replace("_"," ")}',f'fonction SciPy {name}']
    if as_poly:alias=[f'polynôme {nom_poly[name]}',f'polynôme SciPy {name}']
    elif a0 and len(a0.split())>2:alias.insert(0,a0 if re.match(r'fonction|intégrale|moyenne|profil|transformation|symbole|perte|terme',a0) else f'fonction {a0}')
    centre=len(x)//2
    if courbes[0][centre][1] is None: return
    maths.append(dict(cle=('polynome-' if as_poly else 'special-')+propre(name),rubrique='Polynômes orthogonaux' if as_poly else 'Fonctions spéciales',nom=nom,alias=alias,description=exp,
        pied=formule,source=api_source('scipy.special',name),verification=dict(type='polynome' if as_poly else 'fonction',fonction=name,position=variable,args=constants,intervalle=domain),
        figure=dict(modele='courbes',courbes=courbes,abscisse=rep,ordonnee='ordonnée',repere=courbes[0][centre],labels=labels)))

for name,param in polys.items():
    if name not in nom_poly: continue
    f=getattr(special,name)
    dom=(0,13) if 'laguerre' in name else (-3.15,3.15) if 'hermite' in name else (-1,1)
    main_plot(name,f,f'Polynôme {nom_poly[name]}',0,param,dom,True)

for n0 in sorted(set(varargs)|{p for p in vars(special) if getattr(getattr(special,p),'nin',-1)==1}):
    if n0.startswith('_') or redondant.match(n0) or n0 in ('hankel2','modfresnelm','digamma','agm1') or not hasattr(special,n0):continue
    f=getattr(special,n0)
    p=varargs.get(n0)
    if p is None:
        if not re.match(r'^(?:be[riks]|ke[riks]|cosm1|cbrt|cotdg|ellip|erf|expi|gamma|exp|fresnel|it|shichi|sici|sinc|tklmbda|y0|ndtri|wofz|log_wright_bessel|entr|erfi)',n0):continue
        p=(0,(),(.08,4.3))
    a0=nom_fonctions.get(n0)
    title= f'{a0[0].upper()}{a0[1:]} · {n0}' if a0 else f'{n0} — fonction spéciale'
    main_plot(n0,f,title,*p)

# Un essai numérique reproductible par opérateur (pas un score de benchmark).
ops = {
 'signal': (signal, ['convolve','correlate','oaconvolve','fftconvolve','decimate','resample','resample_poly','detrend','hilbert','savgol_filter','medfilt','wiener','find_peaks','peak_prominences','peak_widths','argrelmax','argrelmin','upfirdn','envelope','filtfilt','lfilter','sosfilt','sosfiltfilt','spline_filter','cwt','minimum_phase','lombscargle','periodogram','welch','csd','coherence','stft','istft','spectrogram','chirp','sweep_poly','gausspulse','square','sawtooth','unit_impulse','max_len_seq','freqz','group_delay','freqs','bode','step','dstep','impulse','dimpulse','lsim','dlsim']),
 'ndimage': (ndimage, ['gaussian_filter1d','uniform_filter1d','median_filter','maximum_filter1d','minimum_filter1d','percentile_filter','rank_filter','sobel','prewitt','laplace','gaussian_laplace','gaussian_gradient_magnitude','correlate1d','convolve1d','shift','zoom','spline_filter1d','distance_transform_edt','distance_transform_cdt','binary_dilation','binary_erosion','binary_fill_holes','binary_opening','binary_closing','binary_hit_or_miss','binary_propagation','morphological_gradient','morphological_laplace','white_tophat','black_tophat','label','find_objects','center_of_mass','sum_labels','mean','median','minimum_position','maximum_position','variance']),
 'integrate': (integrate,['trapezoid','simpson','romb','cumulative_trapezoid','cumulative_simpson','quad','quad_vec','fixed_quad','dblquad','tplquad','nquad','solve_ivp','tanhsinh','qmc_quad']),
 'interpolate': (interpolate,['CubicSpline','PchipInterpolator','Akima1DInterpolator','BarycentricInterpolator','KroghInterpolator','CubicHermiteSpline','UnivariateSpline','InterpolatedUnivariateSpline','LSQUnivariateSpline','interp1d','lagrange','RBFInterpolator','BPoly','PPoly','BSpline','make_interp_spline','make_smoothing_spline','make_lsq_spline']),
 'optimize': (optimize,['bisect','brentq','brenth','ridder','newton','toms748','root_scalar','fsolve','fixed_point','golden','fminbound','curve_fit','least_squares','lsq_linear','nnls','linprog','milp','linear_sum_assignment','isotonic_regression']),
}
series=np.array([1,3,2,6,5,4,9,4,3,2,7,11,5,2,7,8,9],dtype=float)
sig=np.array([.23,.44,.78,.3,-.33,-.84,-.73,-.1,.56,.81,.47,-.14,-.65,-.84,-.37,.08,.37,.81,.53,.1,-.52,-.46,-.77,-.18,.52,.94,.75,.04,-.6,-.78,-.4,.14])
kernel=np.array([.2,.54,.26]); masque=np.array([0,1,1,0,1,0,0,1,1,1,0,1,0,0,1,0,0],dtype=bool)
xi=np.array([0.,1.3,2.8,3.82,5.25,6.3,7.6]); yi=np.array([2.,2.7,3.1,2.3,4.7,4.6,5.9]); xfine=np.linspace(xi.min(),xi.max(),43)
opt=lambda x: np.exp(x)+x*x-4.2
integ=lambda x: np.cos(1.3*x)+.18*x*x


def demonstration(mod,name):
    if mod=='signal':
        f=getattr(signal,name)
        if name in ('convolve','correlate','fftconvolve','oaconvolve'):return sig,f(sig,kernel,'same'),'signal de 32 points et noyau [0,2 ; 0,54 ; 0,26]','même fenêtre de sortie'
        if name=='decimate':return sig,f(sig,2,ftype='fir'),'filtre FIR puis un point sur deux','facteur de décimation = 2'
        if name=='resample':return sig,f(sig,23),'rééchantillonnage de 32 à 23 points via Fourier','traitement supposant la périodicité'
        if name=='resample_poly':return sig,f(sig,3,2),'montée par 3 et descente par 2 autour d’un filtre','rapport = 3/2'
        if name=='detrend':return series,f(series),'retrait d’une droite ajustée aux données','ajustement linéaire'
        if name=='hilbert':return sig,np.imag(f(sig)),'partie imaginaire du signal analytique','transformée de Hilbert'
        if name=='savgol_filter':return series,f(series,7,2),'polynômes locaux de degré 2 sur 7 points','fenêtre 7, degré 2'
        if name=='medfilt':return series,f(series,5),'médiane de fenêtre de taille 5','médiane locale'
        if name=='wiener':return series,f(series,5),'filtrage de Wiener local, 5 points','lissage local de Wiener'
        if name=='find_peaks':return series,f(series,prominence=3)[0],'indices des maxima de proéminence au moins 3','proéminence minimale = 3'
        if name=='peak_prominences':return series,f(series,signal.find_peaks(series)[0])[0],'écarts verticaux au plus haut des deux pieds des pics','hauteurs topographiques'
        if name=='peak_widths':return series,f(series,signal.find_peaks(series)[0],rel_height=.67)[0],'largeur de chaque pic à un niveau relatif à sa proéminence','niveau relatif = 0,67'
        if name in ('argrelmax','argrelmin'):return series,f(series,order=2)[0],'indices comparés aux deux voisins de chaque côté','voisinage = 2'
        if name=='upfirdn':return sig,f(kernel,sig,up=2,down=3),'intercaler des zéros, filtrer puis décimer','2 en montée, 3 en descente'
        if name=='envelope':return sig,f(sig,bp_in=(1,8),residual=None),'enveloppe d’une bande choisie du signal','fréquences discrètes 1 à 7'
        if name=='lfilter':return series,f([.26,.12],[1,-.4,.15],series),'filtre causal avec polynômes numérateur et dénominateur','mémoire dans le dénominateur'
        if name=='filtfilt':return series,f([.37,.12],[1,-.4,.15],series),'même filtre en aller et retour pour annuler le déphasage','filtrage aller-retour'
        if name in ('sosfilt','sosfiltfilt'):
            sos=signal.butter(4,.33,output='sos');return sig,f(sos,sig),'cascade de sections du second ordre'+(' en aller-retour' if name.endswith('filtfilt') else ''),'coupe Butterworth normalisée 0,33'
        if name=='minimum_phase':
            fir=signal.firwin(17,.39);return fir,f(fir),'conversion d’un FIR symétrique en FIR à phase minimum','bande relative 0,39'
        if name=='lombscargle':
            X=np.array([.2,.5,1.3,1.4,1.81,2.65,2.7,3.52,4.2,4.47,5.2,5.6]);Y=np.sin(X*2.45)+.15*np.cos(X*9)
            return Y,f(X,Y,np.linspace(.5,9.4,27),normalize=True),'fréquences d’un signal échantillonné à dates irrégulières','grille de fréquences angulaires'
        if name in ('periodogram','welch'):
            kw={'nperseg':12} if name=='welch' else {};a,b=f(sig,fs=32,**kw);return sig,b,'densité spectrale estimée'+(' en moyennant des segments' if name=='welch' else ' sur toute la série'),'cadence 32 Hz'
        if name in ('coherence','csd'):
            a,b=f(sig,np.roll(sig,3)+np.sin(np.arange(sig.size)*1.69)*.18,fs=32,nperseg=12);return sig,np.abs(b),'relation spectrale à une deuxième série retardée et perturbée','cadence 32 Hz · blocs de 12'
        if name in ('stft','spectrogram'):
            ff,tt,z=f(sig,nperseg=10,fs=32,noverlap=6);return sig,np.abs(z[2]),'évolution du contenu fréquentiel par fenêtres','rang fréquentiel 2'
        if name=='istft':
            ff,tt,z=signal.stft(sig,fs=32,nperseg=8,noverlap=4);return np.abs(z[2]),f(z,fs=32,nperseg=8,noverlap=4)[1],'recomposition par recouvrement des fenêtres','blocs de 8 points'
        if name in ('chirp','sweep_poly','gausspulse','square','sawtooth'):
            x=np.linspace(0,1,58)
            args={'chirp':(2.2,1,6.2),'sweep_poly':([2.8,.6,2.1],),'gausspulse':(4.3,.73), 'square':(.29,), 'sawtooth':(.67,)}[name]
            return x,f(2*np.pi*x*2.2 if name in ('square','sawtooth') else (x-.5 if name=='gausspulse' else x),*args),'forme calculée par le générateur de signal','fenêtre de 0 à 1 s'
        if name=='unit_impulse':return np.arange(11),f(11,4),'unité au seul indice 4','indice 4 sur 11'
        if name=='max_len_seq':return [1,0,1,1],f(4,state=[1,0,1,1])[0],'cycle d’un registre à rétroaction linéaire de longueur maximale','état initial 1011'
        if name=='freqz':return kernel,np.abs(f(kernel,[1,-.31],worN=32)[1]),'module de la réponse en fréquence du filtre numérique','coefficients du numérateur en bleu'
        if name=='group_delay':return kernel,f((kernel,[1,-.31]),w=32)[1],'retard de groupe calculé aux fréquences de la grille','dérivée opposée de la phase'
        if name=='freqs':return [.34,.64,1.1,1.5],np.abs(f([.34,.64],[1.,1.1,1.5],worN=np.linspace(0,4.2,32))[1]),'module de la réponse en fréquence du système analogique','pulsations 0 à 4,2'
        if name=='bode':return [1,1.1,1.5],f(([.34,.64],[1.,1.1,1.5]),n=30)[1],'amplitude en décibels du transfert analogique','20 log₁₀ du module'
        if name in ('step','impulse','dstep','dimpulse'):
            disc=name.startswith('d'); model=([.15,.34],[1,-.53,.22],1) if disc else ([.34,.64],[1.,1.1,1.5]);x,y=f(model,n=34) if disc else f(model,N=34)
            return x,np.asarray(y).ravel(),'réponse du filtre '+('à un échelon' if 'step' in name else 'à une impulsion'),'domaine '+('discret' if disc else 'continu')
    if mod=='ndimage':
        f=getattr(ndimage,name)
        enc={'gaussian_filter1d':((1.55,), 'lissage par noyau gaussien'), 'uniform_filter1d':((5,), 'moyenne mobile uniforme'),
             'median_filter':((3,),'filtrage par médiane'), 'maximum_filter1d':((4,), 'maximum de voisinage'),
             'minimum_filter1d':((4,), 'minimum de voisinage'), 'percentile_filter':((75,5), 'quantile local au 75ᵉ centile'),
             'rank_filter':((1,5),'élément de rang 1 dans chaque fenêtre triée'), 'sobel':((), 'dérivée discrète de Sobel'),
             'prewitt':((), 'dérivée discrète de Prewitt'), 'laplace':((), 'dérivée seconde discrète'),
             'gaussian_laplace':((1.3,), 'dérivée seconde après lissage gaussien'),
             'gaussian_gradient_magnitude':((1.1,), 'module du gradient lissé'), 'shift':((1.75,), 'décalage fractionnaire par interpolation'),
             'zoom':((1.42,), 'agrandissement par interpolation spline'), 'spline_filter1d':((3,), 'préfiltrage en coefficients spline cubiques'),
             'distance_transform_edt':((), 'distance exacte au fond par métrique euclidienne'),
             'distance_transform_cdt':((), 'distance discrète au fond avec un voisinage fixe'),
             'binary_dilation':((), 'ajoute les voisins des points actifs'), 'binary_erosion':((), 'retient les voisins entièrement actifs'),
             'binary_fill_holes':((), 'comble les trous isolés du bord'), 'binary_opening':((), 'érosion puis dilatation'),
             'binary_closing':((), 'dilatation puis érosion'), 'binary_hit_or_miss':((), 'détecte des configurations binaires locales'),
             'morphological_gradient':((3,), 'maximum local moins minimum local'), 'morphological_laplace':((3,), 'maximum local plus minimum local moins deux fois la donnée'),
             'white_tophat':((5,), 'série moins ouverture en niveaux de gris'), 'black_tophat':((5,), 'fermeture en niveaux de gris moins série'),
             'correlate1d':((kernel,), 'produit local avec noyau non retourné'), 'convolve1d':((kernel,), 'produit local avec noyau retourné')}
        if name in enc:
            args,texte=enc[name];x=masque if name.startswith('binary_') or 'distance_transform' in name else series
            if name in ('distance_transform_edt','distance_transform_cdt'):return x,f(x.reshape(17,1)).ravel(),texte,'distances sur ce segment'
            return x,f(x,*args),texte,'modèle unidimensionnel'
        if name=='label':return masque,f(masque)[0],'étiquettes par composante connexe','connectivité le long du segment'
        if name=='find_objects':
            labs=ndimage.label(masque)[0];return labs,[t0[0].stop-t0[0].start for t0 in f(labs)],'boîtes d’emprise des groupes étiquetés','longueurs des tranches obtenues'
        if name in ('center_of_mass','sum_labels','mean','median','variance','minimum_position','maximum_position'):
            labs=ndimage.label(masque)[0]
            return series,f(series,labs,[1,2,3,4,5]),'mesures de l’intensité agrégée par région étiquetée','régions de la figure binaire'
    if mod=='interpolate':
        f=getattr(interpolate,name)
        if name in ('CubicSpline','PchipInterpolator','Akima1DInterpolator','BarycentricInterpolator','KroghInterpolator','UnivariateSpline','InterpolatedUnivariateSpline','make_interp_spline','make_smoothing_spline','lagrange'):
            g=f(xi,yi);return yi, g(xfine), {'CubicSpline':'interpolation cubique avec continuité des deux premières dérivées','PchipInterpolator':'interpolation cubique qui préserve les portions monotones','Akima1DInterpolator':'pentes locales déterminées à la méthode d’Akima','BarycentricInterpolator':'interpolation polynomiale par poids barycentriques','KroghInterpolator':'construction polynomiale de Krogh','UnivariateSpline':'spline qui tolère un résidu de lissage','InterpolatedUnivariateSpline':'spline de degré trois passant par les nœuds','make_interp_spline':'construction d’une base B-spline interpolante','make_smoothing_spline':'spline cubique régularisée par sa courbure','lagrange':'polynôme interpolant exprimé dans la base de Lagrange'}[name], 'points : x irréguliers de 0 à 7,6'
        if name=='CubicHermiteSpline':return yi,f(xi,yi,np.gradient(yi,xi))(xfine),'interpolation avec la valeur et la pente à chaque point','pentes ici approchées par différences'
    if mod=='integrate':
        f=getattr(integrate,name);X=np.linspace(0,3.7,33);Y=integ(X)
        if name in ('trapezoid','simpson','romb','cumulative_trapezoid','cumulative_simpson'):
            kw={'dx':X[1]-X[0]};kw={'x':X, 'initial':0.0} if name.startswith('cumulative') else kw
            rv=f(Y,**kw);return Y,np.atleast_1d(rv),'aire calculée à partir d’échantillons d’une même courbe','intervalle 0 à 3,7'
        if name in ('quad','fixed_quad','tanhsinh'):
            z=f(integ,0,3.7,n=8) if name=='fixed_quad' else f(integ,0,3.7)
            return Y,[z.integral if hasattr(z,'integral') else z[0]],'quadrature de cos(1,3x) + 0,18x²','intervalle 0 à 3,7'
        if name=='solve_ivp':
            x=np.linspace(0,3.7,31);z=f(lambda t,y:-1.4*y+np.sin(t),[0,3.7],[2.3],t_eval=x);return x,z.y[0],'équation différentielle y′ = −1,4 y + sin t','condition initiale y(0)=2,3'
    if mod=='optimize':
        f=getattr(optimize,name)
        tr=[]
        def obj(v):
            o=opt(v);tr.append(float(np.ravel(v)[0]));return o
        if name in ('bisect','brentq','brenth','ridder','toms748','newton','fsolve'):
            root=f(obj,1.1) if name in ('newton','fsolve') else f(obj,0,2.3)
            return tr,[float(np.ravel(root)[0])],'abscisses essayées pour annuler exp(x) + x² − 4,2','résolution de zéro'
        if name=='fixed_point':
            def cible(v):tr.append(float(np.ravel(v)[0]));return np.cos(.87*v)
            return [1.43],[f(cible,1.43)],'recherche de x = cos(0,87 x)','itérations accélérées par défaut'
        if name in ('golden','fminbound'):
            def bowl(v):tr.append(float(v));return (v-1.43)**2+.14*(v-1.43)**4+.27
            z=f(bowl,brack=(0,2.1)) if name=='golden' else f(bowl,0,2.1)
            return tr,[z],'abscisses essayées pour minimiser une fonction convexe','minimum à x = 1,43'
        if name=='linear_sum_assignment':
            X=np.array([[13,5,6,12],[9,8,10,4],[6,4,11,8],[5,7,9,6]])
            a,b=f(X);return X.ravel(),X[a,b],'une colonne distincte par ligne, coûts minimisés','matrice de coût 4 × 4'
        if name=='isotonic_regression':return series,f(series).x,'ajustement qui ne décroît jamais','perte quadratique pondérée'
        if name in ('lsq_linear','nnls','least_squares'):
            A=np.array([[1,2],[3,1],[2,-1],[1,3.1]]);b=np.array([4,0,7,-1]);z=(f(A,b,bounds=(0,3)).x if name=='lsq_linear' else f(A,b)[0] if name=='nnls' else f(lambda x:A@x-b,[1.7,1.2]).x)
            return b,z,'ajustement de deux coefficients aux observations','borne 0 à 3' if name=='lsq_linear' else 'coefficients non négatifs' if name=='nnls' else 'sans bornes ici'
    return None

# Les alias qualifiés séparent technique mathématique, calcul effectif et
# homonymes. Les optimiseurs de racine déjà illustrés par S01–S04 sont exclus.
deja_ops=set('convolve correlate oaconvolve fftconvolve medfilt dlaplace prewitt argrelmin argrelmax convolve1d correlate1d stft istft gaussian_filter1d cubic hermitenorm laplace bisect brenth brentq newton toms748 root_scalar normalize interp1d KroghInterpolator InterpolatedUnivariateSpline'.split())
for mod,(mo,names) in ops.items():
    for name in names:
        if name in deja_ops or not hasattr(mo,name):continue
        with warnings.catch_warnings(),np.errstate(all='ignore'):
            warnings.simplefilter('ignore')
            try:out=demonstration(mod,name)
            except (ValueError,RuntimeError,TypeError,ZeroDivisionError):continue
        if out is None:continue
        X,Y,exp,cond=out
        x=flat(compact(X));y=flat(compact(Y))
        if not x or not y or any(v is None for v in y):continue
        var=any(v!=y[0] for v in y)
        rub={'signal':'Calcul sur signaux','ndimage':'Filtres et morphologie','interpolate':'Interpolation numérique','integrate':'Intégration numérique','optimize':'Optimisation numérique'}[mod]
        if len(y)>=10 and var and all(isinstance(v,(int,float)) for v in x+y):
            courbes=[[[i,int(v) if isinstance(v,bool) else v] for i,v in enumerate(a0[:64])] for a0 in [x,y]]
            figure=dict(modele='courbes',courbes=courbes,abscisse='indice',ordonnee='valeur',labels=[['entrée',0],['sortie',1]])
        else:
            figure=dict(modele='trace',entrees=x[:16],appel=name,valeurs=y[:16],texte=cond)
        maths.append(dict(cle=f'{mod}-{propre(name)}',rubrique=rub,nom=f'{name} — {exp.split(",")[0]}',
            alias=[f'calcul SciPy {name}',f'{name.replace("_"," ")} en {rub.lower()}'],
            description=f'{exp[0].upper()}{exp[1:]}. {cond[0].upper()}{cond[1:]}. {len(y)} valeur(s) de sortie ; début : {", ".join(map(str,y[:5]))}.',pied=cond,source=api_source('scipy.'+mod,name),
            verification=dict(type='traitement',module=mod,fonction=name,entrees=x,valeurs=y),figure=figure))
pack('maths',maths)
print('Mathématiques:',len(maths),'notions inspectées et calculées')
