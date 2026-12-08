INSERT INTO services (name, description, unit, price, active) VALUES
    ('Wash & Fold', 'Everyday wash, dry and neatly folded.', 'item', 3.50, TRUE),
    ('Ironing', 'Steam pressed and hanger ready.', 'item', 2.25, TRUE),
    ('Dry Cleaning', 'Gentle professional cleaning for delicate garments.', 'item', 12.00, TRUE),
    ('Stain Treatment', 'Targeted pre-treatment for common stains.', 'item', 5.00, TRUE);

INSERT INTO pickup_slots (starts_at, ends_at, capacity, active) VALUES
    (
        DATE_ADD(CURRENT_DATE, INTERVAL 1 DAY) + INTERVAL 9 HOUR,
        DATE_ADD(CURRENT_DATE, INTERVAL 1 DAY) + INTERVAL 11 HOUR,
        20,
        TRUE
    ),
    (
        DATE_ADD(CURRENT_DATE, INTERVAL 1 DAY) + INTERVAL 13 HOUR,
        DATE_ADD(CURRENT_DATE, INTERVAL 1 DAY) + INTERVAL 15 HOUR,
        20,
        TRUE
    ),
    (
        DATE_ADD(CURRENT_DATE, INTERVAL 2 DAY) + INTERVAL 9 HOUR,
        DATE_ADD(CURRENT_DATE, INTERVAL 2 DAY) + INTERVAL 11 HOUR,
        20,
        TRUE
    ),
    (
        DATE_ADD(CURRENT_DATE, INTERVAL 2 DAY) + INTERVAL 16 HOUR,
        DATE_ADD(CURRENT_DATE, INTERVAL 2 DAY) + INTERVAL 18 HOUR,
        20,
        TRUE
    );
    