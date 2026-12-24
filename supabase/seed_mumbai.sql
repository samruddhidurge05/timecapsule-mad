-- Fictional Demonstration Data for TimeCapsule (Mumbai / Borivali / Mira Road / Uttan)
-- Run this in Supabase Dashboard -> SQL Editor AFTER running supabase/schema.sql

insert into public.memories (
  memory_id, creator_id, creator_display_name, title, category, location_name,
  latitude, longitude, visibility, unlock_type, unlock_radius, cover_image_path, is_active, is_demo_data
) values
  ('11111111-1111-4111-8111-111111111101', null, 'Demo Archivist (Fictional)', 'The Sunset I Will Never Forget', 'Nostalgia', 'Gorai Beach, Borivali West', 19.2421, 72.7850, 'PUBLIC', 'GPS', 150, '', true, true),
  ('11111111-1111-4111-8111-111111111102', null, 'Demo Archivist (Fictional)', 'Stories Written in Stone', 'Heritage', 'Kanheri Caves, SGNP', 19.2089, 72.9062, 'PUBLIC', 'GPS', 120, '', true, true),
  ('11111111-1111-4111-8111-111111111103', null, 'Demo Archivist (Fictional)', 'A Breath of Fresh Air', 'Nature', 'Sanjay Gandhi National Park', 19.2147, 72.9106, 'PUBLIC', 'GPS', 150, '', true, true),
  ('11111111-1111-4111-8111-111111111104', null, 'Anonymous Explorer (Demo)', 'My Evening Escape', 'Personal Reflections', 'Swatantrya Veer Savarkar Udyan, Borivali', 19.2314, 72.8511, 'PUBLIC', 'GPS', 100, '', true, true),
  ('11111111-1111-4111-8111-111111111105', null, 'Demo Archivist (Fictional)', 'Morning Thoughts', 'Inspiration', 'Shaheed Major Kaustubh Rane Joggers Park, Mira Road', 19.2813, 72.8689, 'PUBLIC', 'GPS', 100, '', true, true),
  ('11111111-1111-4111-8111-111111111106', null, 'Demo Archivist (Fictional)', 'Evening Aarti Echoes', 'Heritage', 'ISKCON Mira Road', 19.2855, 72.8742, 'PUBLIC', 'GPS', 100, '', true, true),
  ('11111111-1111-4111-8111-111111111107', null, 'Demo Archivist (Fictional)', 'Post-Monsoon Walk', 'Friendship', 'Late Rambhau Mhalgi Udyan, Mira Road', 19.2792, 72.8615, 'PUBLIC', 'GPS', 100, '', true, true),
  ('11111111-1111-4111-8111-111111111108', null, 'Demo Archivist (Fictional)', 'Quiet Afternoon Chapter', 'College Life', 'Dnyan Jyoti Savitribai Phule Udyan, Mira Road', 19.2830, 72.8598, 'PUBLIC', 'GPS', 100, '', true, true),
  ('11111111-1111-4111-8111-111111111109', null, 'Demo Archivist (Fictional)', 'Lanterns at Beverly Park', 'Nostalgia', 'Reservation No. 299 Garden, Beverly Park', 19.2901, 72.8695, 'PUBLIC', 'GPS', 100, '', true, true),
  ('11111111-1111-4111-8111-111111111110', null, 'Demo Archivist (Fictional)', 'Where Time Slows Down', 'Travel', 'Uttan Virgin Beach', 19.2825, 72.7852, 'PUBLIC', 'GPS', 150, '', true, true),
  ('11111111-1111-4111-8111-111111111111', null, 'Demo Archivist (Fictional)', 'Lighthouse Horizon', 'Travel', 'Uttan Beach', 19.2775, 72.7876, 'PUBLIC', 'QR', 100, '', true, true),
  ('11111111-1111-4111-8111-111111111112', null, 'Demo Archivist (Fictional)', 'Echoes of Vasai Campaign', 'Heritage', 'Chimaji Appa Udyan, Bhayandar', 19.2994, 72.8519, 'PUBLIC', 'GPS', 120, '', true, true)
on conflict (memory_id) do nothing;

insert into public.memory_content (memory_id, message, image_paths, additional_content) values
  ('11111111-1111-4111-8111-111111111101', '[Fictional Demo] We took the last ferry across Gorai Creek just as the Arabian Sea turned copper and gold. Nobody spoke for ten minutes—just the sound of waves and distant temple bells.', '{}', 'Fictional demonstration capsule.'),
  ('11111111-1111-4111-8111-111111111102', '[Fictional Demo] Standing inside the Chaitya Hall, it is humbling to think how many monsoon seasons these basalt carvings have quietly witnessed over two millennia.', '{}', 'Fictional demonstration capsule.'),
  ('11111111-1111-4111-8111-111111111103', '[Fictional Demo] Early morning mist along the Shilonda trail—ten minutes away from the city traffic, yet it feels like another century altogether.', '{}', 'Fictional demonstration capsule.'),
  ('11111111-1111-4111-8111-111111111104', '[Fictional Demo] Every exam season, this quiet bench near the rain trees was where I came to catch my breath and remind myself that everything passes.', '{}', 'Fictional demonstration capsule.'),
  ('11111111-1111-4111-8111-111111111105', '[Fictional Demo] Six laps before sunrise, a cup of cutting chai outside the gate, and a notebook full of plans for the year ahead.', '{}', 'Fictional demonstration capsule.'),
  ('11111111-1111-4111-8111-111111111106', '[Fictional Demo] The courtyard lamps flickering against the dusk sky—a moment of stillness in the middle of a busy week.', '{}', 'Fictional demonstration capsule.'),
  ('11111111-1111-4111-8111-111111111107', '[Fictional Demo] Four friends, one shared umbrella, and an hour of terrible jokes after our last college viva.', '{}', 'Fictional demonstration capsule.'),
  ('11111111-1111-4111-8111-111111111108', '[Fictional Demo] Finished reading an entire novel on the shaded stone bench while the evening breeze picked up.', '{}', 'Fictional demonstration capsule.'),
  ('11111111-1111-4111-8111-111111111109', '[Fictional Demo] Diwali lanterns glowing from the surrounding balconies while children raced paper boats in the puddle.', '{}', 'Fictional demonstration capsule.'),
  ('11111111-1111-4111-8111-111111111110', '[Fictional Demo] Black volcanic rocks, salt air, and an unbroken horizon. No crowds—just the rhythm of the tide.', '{}', 'Fictional demonstration capsule.'),
  ('11111111-1111-4111-8111-111111111111', '[Fictional Demo] Climbed up toward the lighthouse path before sunset. Leave a story here if you made it up the hill.', '{}', 'Fictional demonstration capsule.'),
  ('11111111-1111-4111-8111-111111111112', '[Fictional Demo] A quiet tribute to Maratha heritage nestled right in the heart of Bhayandar.', '{}', 'Fictional demonstration capsule.')
on conflict (memory_id) do nothing;

insert into public.memory_trails (trail_id, title, description, memory_ids, is_active) values
  ('trail_mumbai_sunset', 'Mumbai Sunset Trail', 'Coastal capsules from Gorai Creek to the quiet shores of Uttan.', array['11111111-1111-4111-8111-111111111101'::uuid, '11111111-1111-4111-8111-111111111110'::uuid, '11111111-1111-4111-8111-111111111111'::uuid], true),
  ('trail_borivali_nature', 'Borivali Nature Trail', 'Forest paths, ancient caves, and neighborhood greens in Borivali.', array['11111111-1111-4111-8111-111111111103'::uuid, '11111111-1111-4111-8111-111111111102'::uuid, '11111111-1111-4111-8111-111111111104'::uuid], true),
  ('trail_mira_road', 'Mira Road Memories', 'Everyday stories from parks and courtyards across Mira Road.', array['11111111-1111-4111-8111-111111111105'::uuid, '11111111-1111-4111-8111-111111111107'::uuid, '11111111-1111-4111-8111-111111111108'::uuid, '11111111-1111-4111-8111-111111111109'::uuid], true),
  ('trail_heritage', 'Heritage Discovery Trail', 'Stone caves, temples, and historic landmarks across North Mumbai.', array['11111111-1111-4111-8111-111111111102'::uuid, '11111111-1111-4111-8111-111111111106'::uuid, '11111111-1111-4111-8111-111111111112'::uuid], true)
on conflict (trail_id) do nothing;
