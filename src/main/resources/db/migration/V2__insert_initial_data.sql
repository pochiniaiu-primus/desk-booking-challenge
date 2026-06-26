INSERT INTO locations (id, name, city, address) VALUES
                                                    (1, 'Hannover Mitte', 'Hannover', 'Königstraße 1, 30175 Hannover'),
                                                    (2, 'Hannover Nordstadt', 'Hannover', 'Callinstraße 10, 30167 Hannover'),
                                                    (3, 'Hannover Linden', 'Hannover', 'Limmerstraße 25, 30451 Hannover');

INSERT INTO desks (id, location_id, code, floor_number, area, active) VALUES
                                                                          (1, 1, 'HM-001', 1, 'Open Space A', TRUE),
                                                                          (2, 1, 'HM-002', 1, 'Open Space A', TRUE),
                                                                          (3, 1, 'HM-003', 2, 'Quiet Area', TRUE),
                                                                          (4, 1, 'HM-004', 2, 'Focus Room', TRUE),

                                                                          (5, 2, 'HN-001', 1, 'Open Space B', TRUE),
                                                                          (6, 2, 'HN-002', 1, 'Open Space B', TRUE),
                                                                          (7, 2, 'HN-003', 2, 'Quiet Area', TRUE),
                                                                          (8, 2, 'HN-004', 2, 'Window Area', TRUE),

                                                                          (9, 3, 'HL-001', 1, 'Open Space C', TRUE),
                                                                          (10, 3, 'HL-002', 1, 'Open Space C', TRUE),
                                                                          (11, 3, 'HL-003', 2, 'Quiet Area', TRUE),
                                                                          (12, 3, 'HL-004', 2, 'Creative Area', TRUE);

INSERT INTO desk_features (desk_id, feature) VALUES
                                                 (1, 'HEIGHT_ADJUSTABLE'),
                                                 (1, 'DUAL_MONITOR'),

                                                 (2, 'DUAL_MONITOR'),

                                                 (3, 'QUIET_AREA'),
                                                 (3, 'HEIGHT_ADJUSTABLE'),

                                                 (4, 'QUIET_AREA'),
                                                 (4, 'DUAL_MONITOR'),

                                                 (5, 'HEIGHT_ADJUSTABLE'),

                                                 (6, 'DUAL_MONITOR'),

                                                 (7, 'QUIET_AREA'),
                                                 (7, 'DUAL_MONITOR'),

                                                 (8, 'HEIGHT_ADJUSTABLE'),
                                                 (8, 'DUAL_MONITOR'),

                                                 (9, 'HEIGHT_ADJUSTABLE'),

                                                 (10, 'DUAL_MONITOR'),

                                                 (11, 'QUIET_AREA'),
                                                 (11, 'HEIGHT_ADJUSTABLE'),

                                                 (12, 'QUIET_AREA'),
                                                 (12, 'DUAL_MONITOR'),
                                                 (12, 'HEIGHT_ADJUSTABLE');

SELECT setval(pg_get_serial_sequence('locations', 'id'), (SELECT MAX(id) FROM locations));
SELECT setval(pg_get_serial_sequence('desks', 'id'), (SELECT MAX(id) FROM desks));