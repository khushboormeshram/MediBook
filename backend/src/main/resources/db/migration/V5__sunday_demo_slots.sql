-- Give the demo data Sunday coverage so a doctor with free slots exists on
-- every day of the week (development data only).
INSERT INTO doctor_availability(doctor_id,day_of_week,start_time,end_time,slot_minutes,break_start,break_end)
SELECT u.id, v.day, v.st::time, v.et::time, v.mins, v.bs::time, v.be::time
FROM (VALUES
 ('dr.priya@medibook.local','SUNDAY','10:00','14:00',30,'12:00','12:30'),
 ('dr.vikram@medibook.local','SUNDAY','09:00','12:00',30,'10:30','11:00')
) AS v(email,day,st,et,mins,bs,be)
JOIN app_user u ON u.email = v.email
JOIN doctor_profile d ON d.user_id = u.id
WHERE NOT EXISTS (SELECT 1 FROM doctor_availability a WHERE a.doctor_id = u.id AND a.day_of_week = v.day);
