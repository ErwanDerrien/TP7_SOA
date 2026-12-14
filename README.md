# TD7 - De services à microservices (Spring Boot)

Travail réalisé dans le cadre du cours de SOA (INSA Toulouse), par Erwan Derrien.

Une application e-commerce est découpée en microservices :

- **OrderService** (port 8081) : gestion des commandes, délègue la vérification du stock à InventoryService.
- **InventoryService** (port 8082) : gestion du stock et des commandes en attente d'approvisionnement.
- **CustomerService** : conçu, non implémenté (OrderService ne stocke que le `customerId`).

Chaque microservice a sa **propre base de données** (H2 en mémoire), au lieu d'une base centralisée. Ils communiquent en REST/JSON.

## Architecture

![Architecture microservices](diagrammes-png/02-apres-microservices.png)

Avant (base centralisée) :

![Avant](diagrammes-png/01-avant-bdd-centralisee.png)

Modèle de données de chaque service :

![Modèle de données](diagrammes-png/04-modele-donnees.png)

## Fonctionnalité de bout en bout : passer une commande

![Séquence de création d'une commande](diagrammes-png/03-sequence-creation-commande.png)

`POST /orders` sur OrderService appelle `POST /products/{id}/reserve` sur InventoryService :

| Cas | Réponse d'InventoryService | Résultat côté OrderService |
|---|---|---|
| Stock suffisant | `200`, stock décrémenté | `201`, commande `CONFIRMEE` |
| Stock insuffisant | `409` | `201`, commande `EN_ATTENTE_APPROVISIONNEMENT`, ajoutée aux `pending-orders` d'InventoryService |
| Produit inconnu | `404` | `404`, `Produit inconnu` |
| InventoryService arrêté | (aucune réponse) | `503`, `InventoryService indisponible` |

## Contenu du dépôt

```
order-service/          Microservice des commandes (Spring Boot, Maven)
inventory-service/      Microservice du stock (Spring Boot, Maven)
diagrammes-png/         Diagrammes d'architecture (images)
diagrammes-puml/        Sources PlantUML des diagrammes
TP7_SOA.postman_collection.json   Requêtes Postman de la démo
Demo.md                 Déroulé détaillé de la démo
```

## Prérequis

- Java 21
- Maven (ou le wrapper `./mvnw` fourni dans chaque projet)
- Postman (pour tester)

## Lancer les services

Dans deux terminaux séparés, à la racine du dépôt :

```bash
cd inventory-service
./mvnw spring-boot:run
```

```bash
cd order-service
./mvnw spring-boot:run
```

Les services démarrent sur les ports **8082** (InventoryService) et **8081** (OrderService). Au démarrage, InventoryService crée deux produits : **Clavier** (stock 10) et **Souris** (stock 0).

Les bases étant en mémoire, les données repartent de cet état à chaque redémarrage.

### Dans Eclipse

1. **File → Import… → Maven → Existing Maven Projects**.
2. **Root Directory** : le dossier du dépôt. Eclipse détecte `order-service` et `inventory-service`, coche les deux puis **Finish**.
3. Clic droit sur `InventoryServiceApplication` → **Run As → Java Application**, puis pareil pour `OrderServiceApplication`.

## Endpoints

### InventoryService (8082)

| Méthode | Chemin | Rôle |
|---|---|---|
| GET | `/products` | Lister les produits |
| GET | `/products/{id}` | Récupérer un produit |
| POST | `/products` | Ajouter un produit |
| PUT | `/products/{id}` | Mettre à jour un produit |
| DELETE | `/products/{id}` | Supprimer un produit |
| GET | `/products/{id}/stock?quantity=` | Vérifier le stock |
| POST | `/products/{id}/reserve?quantity=` | Réserver du stock (`409` si insuffisant) |
| GET | `/pending-orders` | Lister les commandes en attente (filtre optionnel `?productId=`) |
| POST | `/pending-orders` | Enregistrer une commande en attente |

### OrderService (8081)

| Méthode | Chemin | Rôle |
|---|---|---|
| GET | `/orders` | Lister les commandes |
| GET | `/orders/{id}` | Récupérer une commande |
| POST | `/orders` | Créer une commande (vérifie et réserve le stock) |
| PUT | `/orders/{id}` | Mettre à jour une commande |
| DELETE | `/orders/{id}` | Supprimer une commande |
| GET | `/stock/{productId}?quantity=` | Vérifier le stock (délégué à InventoryService) |

Exemple de corps pour `POST /orders` :

```json
{"customerId": 1, "productId": 1, "quantity": 3}
```

## Tester

Importer `TP7_SOA.postman_collection.json` dans Postman. Le déroulé complet de la démo, avec les résultats attendus, est dans [Demo.md](Demo.md).

## Choix et limites

- Une base par microservice, sans jointure : `orders` ne stocke que des références (`customerId`, `productId`).
- Communication synchrone en REST : OrderService dépend de la disponibilité d'InventoryService (d'où le `503`).
- L'URL d'InventoryService est configurée dans `order-service/src/main/resources/application.properties` (`inventory.url`), sans service de découverte.
- Une commande ne porte qu'un seul produit (pas de table `order_item`).
- Pas de transaction distribuée : si l'enregistrement dans `pending-orders` échoue après la sauvegarde de la commande, il n'y a pas de rollback.
- Le réapprovisionnement ne relance pas automatiquement les commandes en attente : InventoryService les liste seulement.
- `PUT /orders/{id}` ne modifie pas le stock.
- Bases H2 en mémoire : adaptées à une démo, une vraie base par service serait nécessaire en production.

## Utilisation de l'IA

Un assistant d'IA (Claude, d'Anthropic) a été utilisé comme outil d'aide uniquement : explications, aide au débogage et relecture. Le travail a été réalisé, testé et compris par l'auteur, qui en assume le contenu.
