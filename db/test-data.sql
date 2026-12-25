-- Fixed test data, loaded before every API test of both apps. Product 3 has only one piece in stock,
-- product 4 is above the payment limit of 5,000 EUR, so its checkout is declined.
delete from shipment;
delete from payment;
delete from order_line;
delete from orders;
delete from reservation_item;
delete from reservation;
delete from stock;
delete from product;

insert into product (id, name, description, price) values
    (1, 'Coffee mug', 'White porcelain mug, 300 ml', 10.00),
    (2, 'Tea pot', 'Glass tea pot, 1 litre', 5.50),
    (3, 'Espresso cup', 'Porcelain espresso cup', 12.00),
    (4, 'Designer sofa', 'Three-seater, leather', 6000.00);

insert into stock (product_id, available) values
    (1, 100),
    (2, 100),
    (3, 1),
    (4, 10);
