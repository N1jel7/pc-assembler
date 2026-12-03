-- Prices in BYN and stock quantities are illustrative, not live offers.
-- Existing catalogue records and user builds are never overwritten.
-- Product references:
-- https://www.amd.com/en/support/downloads/drivers.html/processors/ryzen/ryzen-5000-series/amd-ryzen-5-5600g.html
-- https://www.intel.com/content/www/us/en/products/sku/134587/intel-core-i512400f-processor-18m-cache-up-to-4-40-ghz/specifications.html
-- https://www.asus.com/motherboards-components/motherboards/all-series/prime-b550m-a/techspec/
-- https://www.sapphiretech.com/en/news/sapphire-pulse-rx-6600
-- https://www.asus.com/motherboards-components/graphics-cards/dual/dual-rtx4060-o8g/techspec/

insert into producers (id, name, country)
select nextval('producers_seq'), seed.name, seed.country
from (values ('ASRock','Тайвань'), ('G.Skill','Тайвань'), ('Crucial','США'),
             ('Seagate','США'), ('ARCTIC','Германия'), ('Sapphire','Гонконг')) seed(name,country)
where not exists (select 1 from producers p where lower(p.name) = lower(seed.name));

create temporary table catalog_seed (
    name varchar(255), type_code varchar(32), producer varchar(255),
    price numeric(12,2), stock integer, specs jsonb
) on commit drop;

insert into catalog_seed values
('AMD Ryzen 5 5600', 'CPU', 'AMD', 299, 25, '{"socket":"AM4","supported_memory_types":"DDR4","max_memory_gb":"128","max_memory_speed_mts":"3200","tdp_w":"65","integrated_graphics":"false","cores":"6","cpu_frequency_ghz":"4.4"}'::jsonb),
('AMD Ryzen 5 5600G', 'CPU', 'AMD', 329, 25, '{"socket":"AM4","supported_memory_types":"DDR4","max_memory_gb":"128","max_memory_speed_mts":"3200","tdp_w":"65","integrated_graphics":"true","cores":"6","cpu_frequency_ghz":"4.4"}'::jsonb),
('AMD Ryzen 7 5700G', 'CPU', 'AMD', 449, 25, '{"socket":"AM4","supported_memory_types":"DDR4","max_memory_gb":"128","max_memory_speed_mts":"3200","tdp_w":"65","integrated_graphics":"true","cores":"8","cpu_frequency_ghz":"4.6"}'::jsonb),
('AMD Ryzen 7 5700X', 'CPU', 'AMD', 399, 25, '{"socket":"AM4","supported_memory_types":"DDR4","max_memory_gb":"128","max_memory_speed_mts":"3200","tdp_w":"65","integrated_graphics":"false","cores":"8","cpu_frequency_ghz":"4.6"}'::jsonb),
('AMD Ryzen 5 7600', 'CPU', 'AMD', 549, 25, '{"socket":"AM5","supported_memory_types":"DDR5","max_memory_gb":"128","max_memory_speed_mts":"5200","tdp_w":"65","integrated_graphics":"true","cores":"6","cpu_frequency_ghz":"5.1"}'::jsonb),
('AMD Ryzen 7 7700', 'CPU', 'AMD', 749, 25, '{"socket":"AM5","supported_memory_types":"DDR5","max_memory_gb":"128","max_memory_speed_mts":"5200","tdp_w":"65","integrated_graphics":"true","cores":"8","cpu_frequency_ghz":"5.3"}'::jsonb),
('Intel Core i3-12100', 'CPU', 'Intel', 259, 25, '{"socket":"LGA1700","supported_memory_types":"DDR4, DDR5","max_memory_gb":"128","max_memory_speed_mts":"4800","tdp_w":"60","integrated_graphics":"true","cores":"4","cpu_frequency_ghz":"4.3"}'::jsonb),
('Intel Core i5-12400F', 'CPU', 'Intel', 349, 25, '{"socket":"LGA1700","supported_memory_types":"DDR4, DDR5","max_memory_gb":"128","max_memory_speed_mts":"4800","tdp_w":"65","integrated_graphics":"false","cores":"6","cpu_frequency_ghz":"4.4"}'::jsonb),
('MSI B550M PRO-VDH WIFI', 'MOTHERBOARD', 'MSI', 319, 18, '{"socket":"AM4","memory_type":"DDR4","ram_slots":"4","max_memory_gb":"128","max_memory_speed_mts":"4400","form_factor":"Micro-ATX","m2_slots":"2","sata_ports":"4","pcie_version":"4"}'::jsonb),
('ASUS PRIME B550M-A', 'MOTHERBOARD', 'ASUS', 279, 18, '{"socket":"AM4","memory_type":"DDR4","ram_slots":"4","max_memory_gb":"128","max_memory_speed_mts":"4866","form_factor":"Micro-ATX","m2_slots":"2","sata_ports":"4","pcie_version":"4"}'::jsonb),
('ASRock B550M Pro4', 'MOTHERBOARD', 'ASRock', 289, 18, '{"socket":"AM4","memory_type":"DDR4","ram_slots":"4","max_memory_gb":"128","max_memory_speed_mts":"4733","form_factor":"Micro-ATX","m2_slots":"2","sata_ports":"6","pcie_version":"4"}'::jsonb),
('MSI PRO B660M-A DDR4', 'MOTHERBOARD', 'MSI', 359, 18, '{"socket":"LGA1700","memory_type":"DDR4","ram_slots":"4","max_memory_gb":"128","max_memory_speed_mts":"4800","form_factor":"Micro-ATX","m2_slots":"2","sata_ports":"4","pcie_version":"4"}'::jsonb),
('Kingston Fury Beast DDR4 16GB (2x8GB) 3200', 'RAM', 'Kingston', 119, 40, '{"memory_type":"DDR4","capacity_gb":"16","memory_speed_mts":"3200","memory_modules":"2"}'::jsonb),
('Kingston Fury Beast DDR4 64GB (2x32GB) 3200', 'RAM', 'Kingston', 369, 40, '{"memory_type":"DDR4","capacity_gb":"64","memory_speed_mts":"3200","memory_modules":"2"}'::jsonb),
('Kingston Fury Beast DDR5 16GB (2x8GB) 5200', 'RAM', 'Kingston', 159, 40, '{"memory_type":"DDR5","capacity_gb":"16","memory_speed_mts":"5200","memory_modules":"2"}'::jsonb),
('Kingston Fury Beast DDR5 64GB (2x32GB) 5200', 'RAM', 'Kingston', 549, 40, '{"memory_type":"DDR5","capacity_gb":"64","memory_speed_mts":"5200","memory_modules":"2"}'::jsonb),
('Corsair Vengeance LPX DDR4 32GB (2x16GB) 3200', 'RAM', 'Corsair', 229, 40, '{"memory_type":"DDR4","capacity_gb":"32","memory_speed_mts":"3200","memory_modules":"2"}'::jsonb),
('G.Skill Ripjaws S5 DDR5 32GB (2x16GB) 5200', 'RAM', 'G.Skill', 299, 40, '{"memory_type":"DDR5","capacity_gb":"32","memory_speed_mts":"5200","memory_modules":"2"}'::jsonb),
('Crucial MX500 500GB', 'SSD', 'Crucial', 129, 35, '{"capacity_gb":"500","storage_interface":"SATA"}'::jsonb),
('Crucial MX500 1TB', 'SSD', 'Crucial', 219, 35, '{"capacity_gb":"1000","storage_interface":"SATA"}'::jsonb),
('Crucial MX500 2TB', 'SSD', 'Crucial', 389, 35, '{"capacity_gb":"2000","storage_interface":"SATA"}'::jsonb),
('Crucial P3 1TB', 'SSD', 'Crucial', 179, 35, '{"capacity_gb":"1000","storage_interface":"M.2 NVMe"}'::jsonb),
('Crucial P3 2TB', 'SSD', 'Crucial', 329, 35, '{"capacity_gb":"2000","storage_interface":"M.2 NVMe"}'::jsonb),
('Kingston NV2 1TB', 'SSD', 'Kingston', 169, 35, '{"capacity_gb":"1000","storage_interface":"M.2 NVMe"}'::jsonb),
('Kingston NV2 2TB', 'SSD', 'Kingston', 299, 35, '{"capacity_gb":"2000","storage_interface":"M.2 NVMe"}'::jsonb),
('Samsung 980 1TB', 'SSD', 'Samsung', 229, 35, '{"capacity_gb":"1000","storage_interface":"M.2 NVMe"}'::jsonb),
('Western Digital Blue 1TB', 'HDD', 'Western Digital', 139, 15, '{"capacity_gb":"1000","storage_interface":"SATA"}'::jsonb),
('Seagate BarraCuda 2TB', 'HDD', 'Seagate', 199, 15, '{"capacity_gb":"2000","storage_interface":"SATA"}'::jsonb),
('Seagate BarraCuda 4TB', 'HDD', 'Seagate', 329, 15, '{"capacity_gb":"4000","storage_interface":"SATA"}'::jsonb),
('Corsair CX550', 'PSU', 'Corsair', 189, 20, '{"wattage_w":"550","form_factor":"ATX"}'::jsonb),
('Corsair CX650', 'PSU', 'Corsair', 229, 20, '{"wattage_w":"650","form_factor":"ATX"}'::jsonb),
('Corsair RM750e', 'PSU', 'Corsair', 349, 20, '{"wattage_w":"750","form_factor":"ATX"}'::jsonb),
('Corsair RM850e', 'PSU', 'Corsair', 399, 20, '{"wattage_w":"850","form_factor":"ATX"}'::jsonb),
('Corsair 4000D Airflow Black', 'CASE', 'Corsair', 299, 12, '{"case_mb_form_factors":"ATX, Micro-ATX, Mini-ITX","case_psu_form_factors":"ATX","case_max_gpu_length_mm":"360","case_max_cooler_height_mm":"170","case_max_radiator_mm":"360"}'::jsonb),
('Corsair 4000D Airflow White', 'CASE', 'Corsair', 319, 0, '{"case_mb_form_factors":"ATX, Micro-ATX, Mini-ITX","case_psu_form_factors":"ATX","case_max_gpu_length_mm":"360","case_max_cooler_height_mm":"170","case_max_radiator_mm":"360"}'::jsonb),
('Deepcool AK400', 'CPU_COOLER', 'Deepcool', 89, 22, '{"cooler_sockets":"AM4, AM5, LGA1700","cooler_max_tdp_w":"220","height_mm":"155"}'::jsonb),
('Deepcool AK500', 'CPU_COOLER', 'Deepcool', 149, 22, '{"cooler_sockets":"AM4, AM5, LGA1700","cooler_max_tdp_w":"240","height_mm":"158"}'::jsonb),
('Deepcool AK620', 'CPU_COOLER', 'Deepcool', 199, 22, '{"cooler_sockets":"AM4, AM5, LGA1700","cooler_max_tdp_w":"260","height_mm":"160"}'::jsonb),
('ARCTIC P12 PWM Black', 'CASE_FAN', 'ARCTIC', 29, 50, '{}'::jsonb),
('ARCTIC P12 PWM White', 'CASE_FAN', 'ARCTIC', 35, 0, '{}'::jsonb),
('ARCTIC P14 PWM Black', 'CASE_FAN', 'ARCTIC', 39, 30, '{}'::jsonb),
('Sapphire PULSE Radeon RX 6600 8GB', 'GPU', 'Sapphire', 599, 14, '{"tdp_w":"140","length_mm":"193","pcie_version":"4"}'::jsonb),
('Sapphire PULSE Radeon RX 7600 8GB', 'GPU', 'Sapphire', 749, 14, '{"tdp_w":"185","length_mm":"240","pcie_version":"4"}'::jsonb),
('ASUS Dual GeForce RTX 4060 OC 8GB', 'GPU', 'ASUS', 899, 14, '{"tdp_w":"115","length_mm":"227.2","pcie_version":"4"}'::jsonb);

-- Allocate IDs only for new products. Select the oldest matching producer if duplicates already exist.
create temporary table catalog_new on commit drop as
select nextval('components_seq') as id, seed.*,
       (select id from component_types where code = seed.type_code) as type_id,
       (select id from producers p where lower(p.name) = lower(seed.producer) order by p.id limit 1) as producer_id
from catalog_seed seed
where not exists (select 1 from components c where lower(c.name) = lower(seed.name));

insert into components (id,name,price,stock_quantity,component_type_id,producer_id)
select id,name,price,stock,type_id,producer_id from catalog_new;

insert into specifications (id,value,component_id,type_id)
select nextval('specifications_seq'), entry.value, c.id, st.id
from catalog_new c
cross join lateral jsonb_each_text(c.specs) entry
join specification_types st on st.code = entry.key;

-- Complete public examples and private drafts belong to the existing administrator.
-- No user accounts, passwords, images, or changes to existing builds are introduced.
create temporary table catalog_recipes (
    name varchar(255), visibility varchar(16), status varchar(16), parts jsonb, days integer
) on commit drop;

insert into catalog_recipes values
('Каталог · Офисный AM4','PUBLIC','READY','[{"name":"AMD Ryzen 5 5600G","quantity":1},{"name":"MSI B550M PRO-VDH WIFI","quantity":1},{"name":"Kingston Fury Beast DDR4 16GB (2x8GB) 3200","quantity":1},{"name":"Crucial MX500 500GB","quantity":1},{"name":"Corsair CX550","quantity":1},{"name":"Corsair 4000D Airflow Black","quantity":1},{"name":"Deepcool AK400","quantity":1}]'::jsonb,1),
('Каталог · Учёба и работа Intel','PUBLIC','READY','[{"name":"Intel Core i3-12100","quantity":1},{"name":"MSI PRO B660M-A DDR4","quantity":1},{"name":"Kingston Fury Beast DDR4 16GB (2x8GB) 3200","quantity":1},{"name":"Kingston NV2 1TB","quantity":1},{"name":"Corsair CX550","quantity":1},{"name":"Corsair 4000D Airflow Black","quantity":1},{"name":"Deepcool AK400","quantity":1}]'::jsonb,2),
('Каталог · Домашний без видеокарты','PUBLIC','READY','[{"name":"AMD Ryzen 7 5700G","quantity":1},{"name":"ASRock B550M Pro4","quantity":1},{"name":"Corsair Vengeance LPX DDR4 32GB (2x16GB) 3200","quantity":1},{"name":"Crucial MX500 1TB","quantity":1},{"name":"Corsair CX550","quantity":1},{"name":"Corsair 4000D Airflow Black","quantity":1},{"name":"Deepcool AK400","quantity":1}]'::jsonb,3),
('Каталог · Игровой Full HD AMD','PUBLIC','READY','[{"name":"AMD Ryzen 5 5600","quantity":1},{"name":"ASUS PRIME B550M-A","quantity":1},{"name":"Kingston Fury Beast DDR4 16GB (2x8GB) 3200","quantity":1},{"name":"Crucial P3 1TB","quantity":1},{"name":"Sapphire PULSE Radeon RX 6600 8GB","quantity":1},{"name":"Corsair CX550","quantity":1},{"name":"Corsair 4000D Airflow Black","quantity":1},{"name":"Deepcool AK400","quantity":1}]'::jsonb,4),
('Каталог · Игровой Full HD Intel','PUBLIC','READY','[{"name":"Intel Core i5-12400F","quantity":1},{"name":"MSI PRO B660M-A DDR4","quantity":1},{"name":"Corsair Vengeance LPX DDR4 32GB (2x16GB) 3200","quantity":1},{"name":"Samsung 980 1TB","quantity":1},{"name":"ASUS Dual GeForce RTX 4060 OC 8GB","quantity":1},{"name":"Corsair CX650","quantity":1},{"name":"Corsair 4000D Airflow Black","quantity":1},{"name":"Deepcool AK400","quantity":1}]'::jsonb,5),
('Каталог · Стриминг на AM4','PUBLIC','READY','[{"name":"AMD Ryzen 7 5700X","quantity":1},{"name":"MSI B550M PRO-VDH WIFI","quantity":1},{"name":"Kingston Fury Beast DDR4 64GB (2x32GB) 3200","quantity":1},{"name":"Crucial P3 2TB","quantity":1},{"name":"ASUS Dual GeForce RTX 4060 OC 8GB","quantity":1},{"name":"Corsair RM750e","quantity":1},{"name":"Corsair 4000D Airflow Black","quantity":1},{"name":"Deepcool AK500","quantity":1}]'::jsonb,6),
('Каталог · Старт на AM5','PUBLIC','READY','[{"name":"AMD Ryzen 5 7600","quantity":1},{"name":"MSI MPG B650 Carbon WiFi","quantity":1},{"name":"Kingston Fury Beast DDR5 16GB (2x8GB) 5200","quantity":1},{"name":"Crucial P3 1TB","quantity":1},{"name":"Sapphire PULSE Radeon RX 7600 8GB","quantity":1},{"name":"Corsair CX650","quantity":1},{"name":"Corsair 4000D Airflow Black","quantity":1},{"name":"Deepcool AK400","quantity":1}]'::jsonb,7),
('Каталог · Универсальный AM5','PUBLIC','READY','[{"name":"AMD Ryzen 7 7700","quantity":1},{"name":"Gigabyte B650 AORUS Elite AX","quantity":1},{"name":"G.Skill Ripjaws S5 DDR5 32GB (2x16GB) 5200","quantity":1},{"name":"Crucial P3 2TB","quantity":1},{"name":"Sapphire PULSE Radeon RX 7600 8GB","quantity":1},{"name":"Corsair RM750e","quantity":1},{"name":"Corsair 4000D Airflow Black","quantity":1},{"name":"Deepcool AK500","quantity":1}]'::jsonb,8),
('Каталог · Тихий рабочий AM5','PUBLIC','READY','[{"name":"AMD Ryzen 5 7600","quantity":1},{"name":"MSI MPG B650 Carbon WiFi","quantity":1},{"name":"G.Skill Ripjaws S5 DDR5 32GB (2x16GB) 5200","quantity":1},{"name":"Crucial MX500 2TB","quantity":1},{"name":"Corsair RM750e","quantity":1},{"name":"Corsair 4000D Airflow Black","quantity":1},{"name":"Deepcool AK620","quantity":1}]'::jsonb,9),
('Каталог · Рабочая станция 64 ГБ','PUBLIC','READY','[{"name":"AMD Ryzen 7 7700","quantity":1},{"name":"Gigabyte B650 AORUS Elite AX","quantity":1},{"name":"Kingston Fury Beast DDR5 64GB (2x32GB) 5200","quantity":1},{"name":"Crucial P3 2TB","quantity":1},{"name":"Seagate BarraCuda 4TB","quantity":1},{"name":"ASUS Dual GeForce RTX 4060 OC 8GB","quantity":1},{"name":"Corsair RM850e","quantity":1},{"name":"Corsair 4000D Airflow Black","quantity":1},{"name":"Deepcool AK620","quantity":1}]'::jsonb,10),
('Каталог · Черновик бюджетного ПК','PRIVATE','DRAFT','[{"name":"AMD Ryzen 5 5600","quantity":1},{"name":"ASUS PRIME B550M-A","quantity":1}]'::jsonb,11),
('Каталог · Черновик будущего AM5','PRIVATE','DRAFT','[{"name":"AMD Ryzen 5 7600","quantity":1}]'::jsonb,12);

create temporary table catalog_builds on commit drop as
select nextval('builds_seq') as id, r.*,
       (select id from app_users where role = 'ADMIN' order by enabled desc,id limit 1) as owner_id
from catalog_recipes r
where not exists (select 1 from builds b where b.name = r.name);

insert into builds (id,name,creation_date,owner_id,visibility,status)
select id,name,current_timestamp - days * interval '1 day',owner_id,visibility,status from catalog_builds;

insert into build_partitions (id,build_id,component_id,quantity)
select nextval('build_partitions_seq'), b.id,
       (select id from components where name = entry.value->>'name' order by id limit 1),
       (entry.value->>'quantity')::integer
from catalog_builds b cross join lateral jsonb_array_elements(b.parts) entry;


