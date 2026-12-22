# Enregistreur (phonographe)

Application qui enregistre les conversations à travers le micro des appareils auditifs d'une personne malentendante, pour qu'elle puisse les réécouter plus tard.

## Personnes

**Personne appareillée** :
La personne qui porte les appareils auditifs et utilise l'application.
_À éviter_ : utilisateur, patient

## Micros

**Appareils** :
Les appareils auditifs de la personne appareillée, connectés en Bluetooth au téléphone. Dans l'interface : « vos appareils ».
Tout autre appareil Bluetooth doté d'un micro (écouteurs, casque) est traité exactement comme des appareils, sans que l'interface le mentionne.
_À éviter_ : écouteurs, prothèses, casque

**Micro utilisé** :
Le micro qui capte le son à un instant donné : celui des appareils ou celui du téléphone. Il est toujours affiché pendant un enregistrement.
_À éviter_ : source, entrée

**Passage aux appareils** :
Les quelques secondes pendant lesquelles le micro des appareils est activé, au démarrage d'un enregistrement.

**Repli téléphone** :
Le micro des appareils n'a pas répondu au démarrage : l'enregistrement se fait avec le téléphone. Signalé par 2 vibrations.

**Déconnexion** :
Les appareils se déconnectent pendant un enregistrement : il continue avec le téléphone et repasse sur les appareils dès leur retour. Signalé par 3 vibrations.

**Pause** :
Un enregistrement suspendu, qui reprendra dans le même enregistrement. Elle vient soit de la personne appareillée (depuis l'écran ou la notification), soit d'une interruption. Elle n'est jamais rappelée par vibration : la notification suffit.

**Interruption** :
Un appel ou une autre application prend le micro pendant un enregistrement. L'enregistrement se met en pause, puis reprend seul dans le même enregistrement dès que le micro est libéré. La reprise est signalée par 1 vibration.
_À éviter_ : coupure, arrêt

## Enregistrements

**Enregistrement** :
Un son capté du début à la fin, avec sa date, sa durée et les micros par lesquels il est passé.
_À éviter_ : transcription (l'application ne produit aucun texte)

**Réécoute** :
Écouter un enregistrement après coup. C'est la seule façon d'utiliser un enregistrement.
