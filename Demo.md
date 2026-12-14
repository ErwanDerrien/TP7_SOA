# Démo TD7 : microservices Spring Boot (14 décembre)
 
## 0. Avant la démo (à faire 10 min avant)
 
1. Vérifier que les ports sont libres :
```bash
lsof -i :8081
lsof -i :8082
```
   (rien ne doit s'afficher, sinon `kill <PID>`) 
2. Eclipse : lancer **inventory-service** (Run As → Java Application) → `Tomcat started on port 8082`
3. Eclipse : lancer **order-service** → `Tomcat started on port 8081`
4. Postman : ouvrir la collection. Les données sont en mémoire (H2) : après chaque redémarrage, on repart de **Clavier = 10** et **Souris = 0**.
 
## 1. Architecture (diagrammes)
 
1. Avant : application avec BDD centralisée.
2. Après : OrderService (8081) + InventoryService (8082), une BDD chacun, communication REST/JSON.
3. CustomerService : conçu, non implémenté (OrderService stocke seulement `customerId`).
4. Une base par service, pas de jointure : `product_id` et `customer_id` sont des références logiques.
## 2. Gestion du stock (InventoryService)
 
| # | Requête | Résultat attendu |
|---|---|---|
| 1 | `GET http://localhost:8082/products` | 2 produits : Clavier (10), Souris (0) |
| 2 | `GET http://localhost:8082/products/1/stock?quantity=5` | `"sufficient": true` |
| 3 | `GET http://localhost:8082/products/2/stock?quantity=1` | `"sufficient": false` |
 
## 3. Vérification du stock via OrderService
 
| # | Requête | Résultat attendu |
|---|---|---|
| 4 | `GET http://localhost:8081/stock/1?quantity=5` | `"sufficient": true` (OrderService délègue à InventoryService) |
 
## 4. Commande confirmée (stock suffisant)
 
| # | Requête | Résultat attendu |
|---|---|---|
| 5 | `POST http://localhost:8081/orders` body JSON `{"customerId": 1, "productId": 1, "quantity": 3}` | `201`, `"status": "CONFIRMEE"` |
| 6 | `GET http://localhost:8082/products/1` | `quantity` = **7** (stock décrémenté) |
 
## 5. Commande en attente d'approvisionnement (stock insuffisant)
 
| # | Requête | Résultat attendu |
|---|---|---|
| 7 | `POST http://localhost:8081/orders` body JSON `{"customerId": 1, "productId": 2, "quantity": 1}` | `201`, `"status": "EN_ATTENTE_APPROVISIONNEMENT"` |
| 8 | `GET http://localhost:8082/pending-orders` | 1 commande en attente (`orderId` 2, `productId` 2) |
 
## 6. Mise à jour du stock
 
| # | Requête | Résultat attendu |
|---|---|---|
| 9 | `PUT http://localhost:8082/products/2` body JSON `{"name": "Souris", "quantity": 20}` | `200`, `quantity` = 20 |
| 10 | `GET http://localhost:8082/pending-orders?productId=2` | La commande en attente du produit 2 est listée |
 
## 7. CRUD des commandes (OrderService)
 
| # | Requête | Résultat attendu |
|---|---|---|
| 11 | `GET http://localhost:8081/orders` | Les 2 commandes |
| 12 | `PUT http://localhost:8081/orders/1` body JSON `{"customerId": 1, "quantity": 3, "status": "LIVREE"}` | `200`, `"status": "LIVREE"` |
| 13 | `DELETE http://localhost:8081/orders/1` | `204` |
 
## 8. Résilience : InventoryService arrêté
 
1. Eclipse : arrêter **inventory-service** (vue Debug → Terminate, pas seulement le carré rouge de la console).
2. Vérifier : `lsof -i :8082` ne doit rien afficher.
3. `POST http://localhost:8081/orders` body JSON `{"customerId": 1, "productId": 1, "quantity": 1}` → `503`, `InventoryService indisponible`.
## 9. Limites à mentionner
 
- Une commande = un seul produit (pas de table `order_item`).
- Appels REST synchrones : OrderService dépend de la disponibilité d'InventoryService.
- Pas de transaction distribuée : si l'appel à `/pending-orders` échoue après l'enregistrement de la commande, il n'y a pas de rollback.
- Le réapprovisionnement (étape 9) ne relance pas automatiquement les commandes en attente : InventoryService les liste seulement.
- `PUT /orders/{id}` ne modifie pas le stock.
- Bases H2 en mémoire : données perdues à chaque redémarrage (en production : une vraie BDD par service, par exemple PostgreSQL).
 