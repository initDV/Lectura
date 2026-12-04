"""Micro-exercices reproductibles scikit-learn, sans données externes."""
import inspect, json, os, re, warnings
from pathlib import Path
import numpy as np
import sklearn
from sklearn.base import ClassifierMixin, is_classifier
from sklearn.utils import all_estimators
from sklearn.mixture import GaussianMixture, BayesianGaussianMixture
from sklearn import metrics
from threadpoolctl import threadpool_limits

assert sklearn.__version__=='1.7.2'
D = Path(os.environ.get('LECTURA_FONDS','/tmp/lectura-fonds-atlas'))
R = Path(os.environ.get('LECTURA_RECOLTE',str(D/'recolte')))
X1 = np.array([[-2.4,-1.1],[-1.7,-.6],[-1.1,-1.1],[-.88,-.12],[-.7,.12],[-.26,-.56],[-.22,1.53],[.2,.61],[.26,-1.14],[.72,-.94],[.9,-.1],[.95,.83],[1.21,.2],[1.36,1.26],[1.58,.65],[1.73,.85],[1.82,-.4],[2.05,.6],[2.25,1.13],[2.3,1.81],[2.8,2.24],[3.45,1.6],[3.72,2.36],[4.25,1.8]])
X=np.column_stack([X1, np.sin(X1[:,0])+.21*X1[:,1], .22*X1[:,0]-.15*X1[:,1]+.7])
Y = 1.3+.84*X[:,0]+1.63*X[:,1]-.7*np.square(X[:,1])+.51*np.cos(X[:,0])
C = np.where(Y > np.median(Y),1,0)
weights=np.array([.3,.44,.54,.65,.7,.8,.8,.82,.85,.88,.95,1.,1.1,1.2,1.35,1.4,1.45,1.43,1.35,1.27,1.19,1.,.97,1.05])
E = np.column_stack([np.linspace(-2.3,3.45,11),np.linspace(-.4,1.6,11)])
E = np.column_stack([E,np.sin(E[:,0])+.21*E[:,1], .22*E[:,0]-.15*E[:,1]+.7])

def fnum(x):
    z=float(x)
    return float(f'{z:.7g}') if np.isfinite(z) else None


def vals(x):
    return [fnum(i) for i in np.asarray(x).ravel()]


def feature(p):
    return re.sub(r'([A-Z][A-Z]+)([A-Z][a-z])',r'\1 \2',re.sub(r'([a-z\d])([A-Z])',r'\1 \2',p)).replace('_',' ')


def clean_class(name):
    return re.sub(r'([a-z\d])([A-Z])',r'\1-\2',re.sub(r'([A-Z][A-Z]+)([A-Z][a-z])',r'\1-\2',name)).lower().replace('_','-')


def resource(obj,n):
    mod='.'.join(obj.__module__.split('.')[:2]); api=f'{mod}.{n}';
    return dict(ref='scikit-learn 1.7.2',url=f'https://scikit-learn.org/1.7/modules/generated/{api}.html',path=api)


modes={
'linear_model':'Modèles linéaires', 'discriminant_analysis':'Analyse discriminante', 'svm':'Marges et noyaux', 'neighbors':'Méthodes de voisinage',
'ensemble':'Assemblages de modèles', 'tree':'Arbres de décision', 'cluster':'Partitionnement', 'decomposition':'Décomposition des données',
'preprocessing':'Transformations des variables', 'random_projection':'Projection aléatoire', 'feature_selection':'Sélection de variables',
'covariance':'Estimateurs de covariance', 'impute':'Complétion de valeurs', 'gaussian_process':'Processus gaussiens',
'cross_decomposition':'Relations entre deux espaces', 'mixture':'Mélanges de distributions', 'manifold':'Géométrie des variétés',
'kernel_approximation':'Représentations approchées de noyaux', 'compose':'Assemblage de transformations', 'neural_network':'Réseaux de neurones',
'naive_bayes':'Modèles bayésiens naïfs', 'isotonic':'Régression monotone', 'dummy':'Prédictions de référence', 'metrics':'Métriques de classification ou régression',
}
# Même procédé (p. ex. algorithme + variante CV ou estimateur incrémental) :
# garder l’idée et non une fiche par façon d’exposer le même modèle.
deja=set('KNeighborsClassifier KNeighborsRegressor DBSCAN SVC SVR LinearSVC DecisionTreeClassifier DecisionTreeRegressor StandardScaler MinMaxScaler RobustScaler PolynomialFeatures SimpleImputer KNNImputer IterativeImputer LogisticRegressionCV RidgeCV RidgeClassifierCV LassoCV LassoLarsCV ElasticNetCV LarsCV OrthogonalMatchingPursuitCV MultiTaskLassoCV MultiTaskElasticNetCV GraphicalLassoCV DummyClassifier PCA IncrementalPCA SparsePCA MiniBatchSparsePCA KernelPCA RFECV RFE SelectFromModel Birch SpectralBiclustering SpectralCoclustering SpectralClustering HDBSCAN KMeans MiniBatchKMeans OPTICS SelfTrainingClassifier LabelPropagation LabelSpreading FunctionTransformer TargetEncoder VotingClassifier VotingRegressor StackingClassifier StackingRegressor ColumnTransformer QuantileRegressor GaussianProcessRegressor GaussianProcessClassifier IsotonicRegression CalibratedClassifierCV _SigmoidCalibration Pipeline FeatureUnion TransformedTargetRegressor SparseRandomProjection GaussianRandomProjection Nystroem RBFSampler LatentDirichletAllocation SparseCoder MiniBatchDictionaryLearning PLSCanonical PLSSVD MDS TSNE SGDOneClassSVM IsolationForest OneClassSVM LocalOutlierFactor BaseEstimator'.split())
# Cas distinctif, rédigé pour les modèles les plus courants et complété par
# un diagnostic de comportement mesuré sur le lot (pas une promesse de score).
texte={
 'Ridge':'Pénalise la somme des carrés des coefficients.', 'Lasso':'Pénalise la somme des valeurs absolues et peut annuler des coefficients.',
 'ElasticNet':'Combine pénalisation absolue et quadratique.', 'Lars':'Suit des changements de variables actives à mesure que le modèle ajuste les résidus.',
 'LassoLars':'Suit un chemin de solutions Lasso par l’algorithme de régression des moindres angles.',
 'OrthogonalMatchingPursuit':'Ajoute un prédicteur puis réajuste conjointement les coefficients du sous-ensemble actif.',
 'BayesianRidge':'Estime les précisions du bruit et de la loi a priori au lieu d’imposer une pénalité fixe.',
 'ARDRegression':'Donne une précision a priori distincte par coefficient.', 'LinearRegression':'Minimise la somme des carrés des erreurs sur les exemples fournis.',
 'HuberRegressor':'Limite la croissance de la pénalité au-delà d’un seuil de résidu.',
 'RANSACRegressor':'Cherche un modèle cohérent avec un sous-ensemble d’observations.',
 'TheilSenRegressor':'Combine des estimations calculées sur des sous-ensembles via une médiane spatiale.',
 'PassiveAggressiveClassifier':'Ajuste les poids lorsque la marge de classification est insuffisante.',
 'QuantileTransformer':'Utilise les rangs empiriques pour transformer la distribution marginale.',
 'PowerTransformer':'Ajuste une transformation de puissance pour réduire l’asymétrie marginale.',
 'Normalizer':'Divise chaque ligne par sa propre norme, au lieu de changer l’échelle colonne par colonne.',
 'MaxAbsScaler':'Divise chaque colonne par sa valeur absolue maximale observée.',
 'MultiLabelBinarizer':'Donne une colonne d’indicateurs par étiquette possible.',
 'OrdinalEncoder':'Attribue un code entier par catégorie d’une colonne ; le nombre ne mesure pas une distance entre catégories.',
 'OneHotEncoder':'Représente chaque catégorie par une colonne indicatrice.',
 'KBinsDiscretizer':'Range chaque valeur dans un intervalle d’une partition par colonne.',
 'SplineTransformer':'Produit des fonctions de base spline évaluées sur chaque caractéristique.',
 'Binarizer':'Remplace chaque valeur par l’indicateur de dépassement d’un seuil.',
 'FactorAnalysis':'Représente des variables observées en termes de facteurs latents et de bruits propres.',
 'TruncatedSVD':'Garde des composantes singulières sans exiger un centrage des colonnes.',
 'FastICA':'Cherche des composantes dont les directions sont aussi indépendantes que possible.',
 'NMF':'Contrainte de signes : facteurs et représentations non négatifs.',
 'DictionaryLearning':'Ajuste à la fois des atomes de dictionnaire et des combinaisons à peu de coefficients actifs.',
 'EmpiricalCovariance':'Estime les variances et covariances directement sur cet échantillon.',
 'LedoitWolf':'Rétracte la matrice empirique vers une matrice diagonale à intensité estimée.',
 'OAS':'Estime une intensité de rétraction de la covariance à partir des données et de leur taille.',
 'ShrunkCovariance':'Applique une intensité de rétraction fixée à l’avance.',
 'MinCovDet':'Recherche un sous-ensemble dont la covariance a un faible déterminant.',
 'GraphicalLasso':'Régularise la matrice de précision inverse de covariance pour la rendre parcimonieuse.',
 'AffinityPropagation':'Échange des messages entre observations pour choisir celles qui représentent des groupes.',
 'AgglomerativeClustering':'Construit le regroupement par fusions successives de sous-ensembles.',
 'MeanShift':'Fait évoluer les centres vers des régions denses déterminées par une bande de voisinage.',
 'BisectingKMeans':'Répartit par divisions successives en deux, au lieu d’initialiser tous les groupes ensemble.',
 'GaussianMixture':'Chaque groupe contribue une densité gaussienne pondérée.',
 'BayesianGaussianMixture':'Une approximation variationnelle règle le poids des composantes, dont certaines deviennent négligeables.',
 'GaussianNB':'Emploie une densité gaussienne par variable conditionnellement à la classe.',
 'BernoulliNB':'Utilise des variables binaires et tient compte de l’absence d’une caractéristique.',
 'MultinomialNB':'Utilise des comptes non négatifs pour les vraisemblances de classes.',
 'ComplementNB':'Estime les poids à partir des observations des autres classes.',
 'CategoricalNB':'Estime, pour chaque classe, une loi catégorielle par colonne.',
 'LinearDiscriminantAnalysis':'Compare les classes en partageant une structure de covariance.',
 'QuadraticDiscriminantAnalysis':'Permet une covariance propre à chaque classe.',
 'ExtraTreesClassifier':'Agrège des arbres aux seuils de séparation plus aléatoires.',
 'ExtraTreesRegressor':'Agrège des prédictions d’arbres aux seuils de séparation plus aléatoires.',
 'ExtraTreeClassifier':'Arbre unique qui examine des seuils aléatoires, et non une forêt entière.',
 'GradientBoostingClassifier':'Ajoute des arbres successifs qui corrigent la perte courante.',
 'HistGradientBoostingClassifier':'Discrétise les caractéristiques en classes avant d’ajuster les arbres successifs.',
 'BaggingClassifier':'Moyenne des prédicteurs voisins formés sur des sous-échantillons.',
 'AdaBoostClassifier':'Accorde davantage d’attention aux observations difficiles aux tours suivants.',
 'RandomForestRegressor':'Agrège des arbres ajustés avec un tirage de lignes et éventuellement de variables.',
 'RadiusNeighborsClassifier':'Limite les voisins par une distance maximale plutôt que par un compte fixé.',
 'RadiusNeighborsRegressor':'Moyenne les réponses des voisins à distance au plus égale au rayon.',
 'NearestCentroid':'Assigne une observation selon sa proximité au représentant de chaque classe.',
 'PLSRegression':'Construit des composantes latentes en cherchant une covariance avec la réponse.',
 'CCA':'Cherche des projections dont la corrélation est maximale entre deux groupes de variables.',
 'PLSCanonical':'Construit conjointement des directions liées dans les deux espaces observés.',
 'SFS':'Compare des sous-ensembles en ajoutant ou en retirant progressivement des variables.',
 'VarianceThreshold':'Écarte des variables sans assez de variance, sans regarder les étiquettes.',
 'SelectKBest':'Retient le nombre demandé de variables selon un score univarié.',
 'GenericUnivariateSelect':'Sélection univariée configurable par type de seuil.',
 'SelectPercentile':'Retient une proportion des variables les mieux classées.',
 'SelectFdr':'Sélectionne des variables selon une règle de contrôle du taux de découvertes fausses.',
 'SelectFpr':'Compare les valeurs p au seuil fourni pour les faux positifs.',
 'SelectFwe':'Applique un seuil corrigé pour les erreurs au niveau de la famille de tests.',
 'AdditiveChi2Sampler':'Approxime un noyau du khi carré sur caractéristiques non négatives.',
 'PolynomialCountSketch':'Projette approximativement des interactions polynomiales sans les énumérer toutes.',
 'SkewedChi2Sampler':'Approxime un noyau du khi carré décalé par des caractéristiques aléatoires.',
 'MissingIndicator':'Expose la présence de valeurs manquantes sous forme de colonnes booléennes.',
 'MultiOutputRegressor':'Ajuste un régresseur indépendant par colonne réponse.',
 'ClassifierChain':'Emploie les étiquettes précédentes comme renseignements dans une suite de modèles.',
}

mistures={'GaussianMixture':GaussianMixture,'BayesianGaussianMixture':BayesianGaussianMixture}
fiches=[]


def input_for(T,name):
    x,y,e=X.copy(), (C if issubclass(T,ClassifierMixin) else Y).copy(), E.copy()
    p=inspect.signature(T).parameters
    params={}
    base={'random_state':3,'n_jobs':1,'n_estimators':8,'n_clusters':3,'n_components':3,'max_iter':120,'verbose':False, 'alpha':.24}
    for k,v in base.items():
        if k in p: params[k]=v
    if name.endswith('NB') or name in ('NMF','DictionaryLearning','AdditiveChi2Sampler','SkewedChi2Sampler'):
        x=np.abs(x);e=np.abs(e)
    if name in ('CategoricalNB','OrdinalEncoder','OneHotEncoder'):
        x=np.rint(np.abs(x)*1.3).astype(int);e=np.rint(np.abs(e)*1.3).astype(int)
        if 'handle_unknown' in p:params['handle_unknown']='ignore' if name=='OneHotEncoder' else 'use_encoded_value';
        if name=='OrdinalEncoder':params['unknown_value']=-1
    if name=='MissingIndicator':x[2,1]=np.nan;x[7,0]=np.nan;e[2,1]=np.nan
    if name=='KBinsDiscretizer':params.update(n_bins=4,encode='ordinal',strategy='quantile')
    if name=='QuantileTransformer':params.update(n_quantiles=11)
    if name=='GaussianMixture' or name=='BayesianGaussianMixture':params['max_iter']=80
    if 'radius' in p:params['radius']=1.75
    if name=='RadiusNeighborsClassifier':params['outlier_label']=0
    if name=='OneHotEncoder':params['sparse_output']=False
    if name=='SplineTransformer':params['n_knots']=4
    if name=='SelectKBest':params['k']=2
    if name in ('SelectPercentile',):params['percentile']=50
    if name in ('SelectFdr','SelectFpr','SelectFwe'):params['alpha']=.4
    if name in ('CCA','PLSRegression','PLSCanonical'):y=np.column_stack([Y, .72*X[:,1]+np.sin(X[:,0])]);params['n_components']=2
    if name in ('PoissonRegressor','GammaRegressor','TweedieRegressor'):y=np.exp(.23*Y)
    if name in ('RandomTreesEmbedding','FeatureHasher','HashingVectorizer','PolynomialCountSketch'):params['n_components' if name=='PolynomialCountSketch' else ('n_features' if name in ('FeatureHasher','HashingVectorizer') else 'n_estimators')]=12
    if name=='MultiLabelBinarizer':x=[['vert','ocre'],['dune'],['ocre','dune'],['vert']];e=[['ocre'],['vert','dune'],[]]
    return x,y,e,params


def demo(name,T):
    mod = T.__module__.split('.')[1]
    if name in deja or mod not in modes or not re.search(r'regressor|classifier|covariance|Scaler|Transformer|Encoder|NB$|Mixture|Clustering|Select|Embedding|Projection|er$',name,re.I) and name not in texte: return
    # Une fiche par idée de famille ; par ex. ExtraTreesClassifier/Regressor
    # est une seule notion, ce sont deux cibles possibles de la forêt.
    if name.endswith('Regressor') and any(n['cle']==clean_class(name[:-9]+'Classifier') for n in fiches):return
    x,y,e,params=input_for(T,name)
    try:
        with warnings.catch_warnings(), np.errstate(all='ignore'):
            warnings.simplefilter('ignore')
            model=T(**params)
            if name in ('MultiLabelBinarizer','OrdinalEncoder','OneHotEncoder','MissingIndicator'):
                model.fit(x)
            else: model.fit(x,y)
            if mod=='covariance' and hasattr(model,'covariance_'):
                z=model.covariance_; before=np.cov(x.T,bias=True); action='covariance estimée'; origin='covariance empirique';
            elif mod=='cluster' and hasattr(model,'labels_'):
                z=model.labels_; before=x; action='groupe attribué à chaque point'; origin='quatre coordonnées par point';
            elif mod=='mixture':
                z=model.predict_proba(e);before=e;action='poids conditionnels des composantes';origin='points d’essai';
            elif is_classifier(model) and hasattr(model,'predict_proba'):
                z=model.predict_proba(e)[:,1];before=e[:,0];action='probabilité de classe étiquetée 1';origin='première coordonnée des points';
            elif is_classifier(model) and hasattr(model,'decision_function'):
                z=model.decision_function(e);before=e[:,0];action='score de décision, non calibré';origin='première coordonnée des points';
            elif hasattr(model,'predict'):
                z=model.predict(e);before=e[:,0];action='prédiction';origin='première coordonnée des points';
            elif hasattr(model,'transform'):
                z=model.transform(e);before=e;action='représentation transformée';origin='points avant transformation';
            else:return
            if hasattr(z,'toarray'):z=z.toarray()
    except (ValueError,TypeError,AttributeError,RuntimeError,OverflowError,ArithmeticError):return
    za=np.asarray(z)
    if not za.size or not np.isfinite(za).all():return
    v=vals(za); inp=vals(before) if name!='MultiLabelBinarizer' else ['ocre','vert + dune','aucune']; inp=[q if q is not None else 'NaN' for q in inp];
    if len(set(v))<2 and len(v)>2:return
    shape='×'.join(map(str,za.shape)); feat=feature(name)
    rubric=modes[mod]
    desc=(texte.get(name,'')+' ' if name in texte else '')+f'Petit jeu synthétique : {len(x)} observations pour apprendre, puis {action}. Sortie {shape} ; premières valeurs {", ".join(str(a) for a in v[:4])}. Ce n’est pas une mesure de performance sur un jeu réel.'
    if za.ndim==1 and len(v)>7 and len(inp)==len(v) and all(isinstance(w,(float,int)) for w in inp):
        form=dict(modele='courbes',mode='points',courbes=[[[a,b] for a,b in zip(inp,v)]],ordonnée=action,abscisse='x₁',ordonnee='sortie',labels=[[action,0]])
    else:
        form=dict(modele='matrice' if za.ndim==2 else 'trace',entrees=inp[:18],valeurs=v[:24],pas=za.shape[1] if za.ndim==2 else 0,appel=name,texte=action,titreX=origin)
    print(name,end=' ')
    fiches.append(dict(cle=clean_class(name),rubrique=rubric,nom=f'{name} — {rubric.lower()}',alias=[f'estimateur scikit learn {feat}',f'modèle {name} en apprentissage'],description=desc,pied=f'{len(x)} observations synthétiques · {action}',source=resource(T,name),
        verification=dict(type='estimateur',nom=name,params=params,sortie=action,valeurs=v,forme=list(za.shape)),figure=form))

with threadpool_limits(limits=1):
    for n,T in sorted(dict(all_estimators() + list(mistures.items())).items()):
        demo(n,T)

# Scores lisibles : témoin fixe par notion, classes/valeurs de vérités
# affichées à part. Pas de variantes d’average érigées en nouvelles cartes.
R0=np.array([1,1,0,0,1,0,1,0,1,0,0,1]);P0=np.array([1,0,0,0,1,1,0,0,1,1,0,1]);
S0=np.array([.93,.37,.1,.29,.78,.74,.44,.15,.86,.53,.2,.96]);T0=np.array([2.3,4.1,2.2,8.1,-1.4,2.7,5.1]);V0=np.array([2.14,3.85,2.63,7.25,-1.62,2.2,6.82]);
cat={
 'balanced_accuracy_score':'Moyenne du rappel des classes, indépendamment de leur fréquence.',
 'matthews_corrcoef':'Coefficient de corrélation de Matthews, exprimé à partir des quatre cellules de confusion.',
 'cohen_kappa_score':'Accord entre deux séries d’annotations corrigé de l’accord attendu avec leurs fréquences marginales.',
 'jaccard_score':'Nombre de positifs communs divisé par la taille de leur union.',
 'fbeta_score':'Moyenne harmonique pondérant précision et rappel ; β=2 favorise le rappel.',
 'hamming_loss':'Fraction d’étiquettes individuelles qui diffèrent.',
 'zero_one_loss':'Fraction de lignes dont la prédiction complète diffère de la cible.',
 'log_loss':'Moyenne de la perte logarithmique attribuée à la probabilité de la classe vraie.',
 'brier_score_loss':'Erreur quadratique entre probabilité annoncée et vérité binaire.',
 'top_k_accuracy_score':'Compte les classes vraies figurant dans les k scores les plus élevés.',
 'hinge_loss':'Mesure la marge manquante quand le score signé est inférieur à un.',
 'd2_log_loss_score':'Compare la perte logarithmique à celle d’une prédiction de référence constante.',
}
reg={
 'explained_variance_score':'Compare la variance des erreurs à la variance de la cible.',
 'max_error':'Mesure le plus grand résidu en valeur absolue.', 'mean_absolute_error':'Moyenne des écarts absolus.',
 'median_absolute_error':'Médiane des écarts absolus, moins sensible aux grandes erreurs isolées.',
 'mean_absolute_percentage_error':'Normalise chaque écart par l’amplitude absolue de la cible.',
 'mean_pinball_loss':'Pondère différemment les sous-estimations et surestimations en fonction du quantile.',
 'd2_absolute_error_score':'Évalue l’amélioration de l’écart absolu par rapport à la référence médiane.',
 'd2_pinball_score':'Évalue l’amélioration de perte quantile par rapport à un quantile constant.',
 'd2_tweedie_score':'Compare la déviance à celle d’une référence moyenne, pour une forme de variance fixée.',
 'mean_poisson_deviance':'Déviance moyenne de Poisson, avec prévisions strictement positives.',
 'mean_gamma_deviance':'Déviance gamma moyenne ; cible et prédictions sont strictement positives.',
 'mean_squared_log_error':'Erreur carrée des logarithmes après ajout de un à chaque valeur.',
 'root_mean_squared_log_error':'Racine de l’erreur quadratique logarithmique.',
}
clust={
 'adjusted_mutual_info_score':'Quantifie l’information commune entre les partitions en retranchant le hasard attendu.',
 'normalized_mutual_info_score':'Normalise l’information mutuelle par une fonction des entropies des deux partitions.',
 'homogeneity_score':'Le partitionnement est homogène quand chaque groupe rassemble une seule classe de référence.',
 'completeness_score':'La complétude demande que les membres d’une même classe de référence restent dans un groupe commun.',
 'v_measure_score':'Moyenne harmonique de l’homogénéité et de la complétude.',
 'fowlkes_mallows_score':'Combine la précision et le rappel quand on regarde les paires classées ensemble.',
 'davies_bouldin_score':'Compare la dispersion de chaque groupe à sa séparation vis-à-vis d’autres groupes.',
 'calinski_harabasz_score':'Rapport entre dispersion des centres et dispersion à l’intérieur des groupes, corrigé par les effectifs.',
 'silhouette_samples':'Pour chaque point, compare la dissimilarité moyenne à son groupe et au groupe voisin le plus proche.',
 'rand_score':'Mesure la part des paires sur lesquelles les deux étiquetages sont d’accord.',
 'adjusted_rand_score':'Corrige l’accord de Rand attendu par hasard à effectifs donnés.',
}
labA=np.array([0,0,0,0,0,0,0,0,1,1,1,1,1,1,1,1,2,2,2,2,2,2,2,2]);labB=labA.copy();labB[[3,6,15]]=1;labB[[10,13]]=0;labB[[7,18,20]]=2;
for table in (cat,reg,clust):
    for name,exp in table.items():
        if not hasattr(metrics,name):continue
        f=getattr(metrics,name);params={}
        if name=='d2_tweedie_score':params['power']=1.3
        if name=='fbeta_score':params['beta']=2
        if 'pinball' in name:params['alpha']=.8
        if table is cat:
            x,y=R0,S0 if re.search(r'log_loss|brier|hinge',name) else P0
            if name=='top_k_accuracy_score':x=np.array([0,1,2,0]);y=np.array([[.42,.3,.28],[.44,.16,.4],[.22,.44,.34],[.49,.07,.44]]);params['k']=2
        elif table is reg:
            delta=2.2 if re.search('poisson|gamma|tweedie|log_error',name) else 0
            x,y=T0+delta,V0+delta
        else:
            x,y=(X,labB) if name in ('davies_bouldin_score','calinski_harabasz_score','silhouette_samples') else (labA,labB)
        try:z=f(x,y,**params)
        except (ValueError,RuntimeError,TypeError):continue
        v=vals(z)
        if not v or any(i is None for i in v):continue
        x0,y0=vals(x),vals(y);s2=v[0] if len(v)==1 else f'{len(v)} mesures individuelles'
        fiches.append(dict(cle='mesure-'+clean_class(name),rubrique='Mesures de partition' if table is clust else 'Mesures de prévision',nom=f'{name} — score calculé',alias=[f'métrique scikit learn {name}',f'calcul de métrique {feature(name)}'],description=f'{exp} Pour le témoin illustré : {s2}. Les deux séries sont fictives ; le score n’est pas un résultat de benchmark.',pied=f'{s2} sur le témoin affiché',source=resource(f,name),
          verification=dict(type='metrique',nom=name,entrees=x.tolist(),predictions=y.tolist(),params=params,resultat=v),figure=dict(modele='trace',entrees=x0[:13],appel=name,valeurs=v if len(v)>1 else [s2,*y0[:8]],texte='séries fictives · résultat calculé')))

(R/'ia.brut.json').write_text('[\n'+',\n'.join('  '+json.dumps(f,ensure_ascii=False,allow_nan=False,separators=(',',':')) for f in fiches)+'\n]\n',encoding='utf8')
print('\nIA:',len(fiches))
