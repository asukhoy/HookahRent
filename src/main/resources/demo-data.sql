-- Учебные данные для профиля dev. Повторный запуск ничего не дублирует.
-- Последняя цифра кода набора — контрольная (алгоритм Дамма, SR-DS-23).

INSERT INTO point (code, name, address) VALUES
    ('PT-0001', 'Демо-точка А (кальянная)', 'ул. Учебная, 1'),
    ('PT-0002', 'Демо-точка Б (хостел)', 'пр. Демонстрационный, 15')
ON CONFLICT (code) DO NOTHING;

INSERT INTO kit (code, point_id, status)
SELECT v.code, p.id, v.status
FROM (VALUES
        ('KIT-0013', 'PT-0001', 'READY'),
        ('KIT-0021', 'PT-0001', 'READY'),
        ('KIT-0037', 'PT-0001', 'NEEDS_SANITATION'),
        ('KIT-0045', 'PT-0002', 'READY')
     ) AS v (code, point_code, status)
JOIN point p ON p.code = v.point_code
ON CONFLICT (code) DO NOTHING;
INSERT INTO tariff(code,name,currency,hourly_rate,cost_cap,max_duration_hours,loss_fee,late_return_fee)
VALUES ('TF-BASE','Базовый','RUB',150,1500,24,10000,500) ON CONFLICT(code) DO NOTHING;
