-- =====================================================================
--  QuizVerse modern football  —  V5
--  Football quizzes now cover 2000-2026 only (3 quizzes, 15 questions each).
--  Removes "Football Laws & Tactics" and replaces all V4 football questions.
-- =====================================================================

DELETE FROM quizzes WHERE author_id = (SELECT id FROM users WHERE username = 'admin')
    AND title IN ('Football Laws & Tactics', 'World Cup Stories', 'Club Football Legends');

INSERT INTO quizzes (title, description, category, difficulty, author_id)
SELECT v.title, v.description, 'SPORTS', 'HARD', u.id
FROM (VALUES
    ('World Cup 2002-2026',           'From Ronaldo in Yokohama to Spain''s triumph in 2026.'),
    ('Champions League & Clubs',      'Modern European nights and title races, 2000-2026.'),
    ('Modern Football Stars',         'Ballon d''Or, transfers, records and Euros, 2000-2026.')
) AS v (title, description)
JOIN users u ON u.username = 'admin';

-- Helper used only by this migration: adds a question to the admin's newest quiz with that title (p_correct = 1..4).
CREATE FUNCTION qv_q5(p_title VARCHAR, p_text VARCHAR, p_correct INT,
                      a VARCHAR, b VARCHAR, c VARCHAR, d VARCHAR) RETURNS VOID AS $$
DECLARE
    v_quiz BIGINT;
    v_id   BIGINT;
    v_pos  INT;
BEGIN
    SELECT max(q.id) INTO v_quiz FROM quizzes q JOIN users u ON u.id = q.author_id
    WHERE q.title = p_title AND u.username = 'admin';
    SELECT count(*) INTO v_pos FROM questions WHERE quiz_id = v_quiz;
    INSERT INTO questions (quiz_id, text, position) VALUES (v_quiz, p_text, v_pos) RETURNING id INTO v_id;
    INSERT INTO answer_options (question_id, text, correct, position) VALUES
        (v_id, a, p_correct = 1, 0),
        (v_id, b, p_correct = 2, 1),
        (v_id, c, p_correct = 3, 2),
        (v_id, d, p_correct = 4, 3);
END;
$$ LANGUAGE plpgsql;

-- ---------------------------------------------------------------- WORLD CUP
SELECT qv_q5('World Cup 2002-2026', 'Who scored Spain''s winning goal in the 2026 World Cup final?', 2, 'Mikel Oyarzabal', 'Ferran Torres', 'Lamine Yamal', 'Dani Olmo');
SELECT qv_q5('World Cup 2002-2026', 'Who won the Golden Ball at the 2026 World Cup?', 1, 'Rodri', 'Lamine Yamal', 'Lionel Messi', 'Kylian Mbappé');
SELECT qv_q5('World Cup 2002-2026', 'How many goals did Golden Boot winner Kylian Mbappé score at the 2026 World Cup?', 3, '7', '8', '10', '12');
SELECT qv_q5('World Cup 2002-2026', 'Who scored Uzbekistan''s first ever World Cup goal, against Colombia in 2026?', 4, 'Eldor Shomurodov', 'Abdukodir Khusanov', 'Jaloliddin Masharipov', 'Abbosbek Fayzullaev');
SELECT qv_q5('World Cup 2002-2026', 'Against which team did Cristiano Ronaldo become the first man to score at six World Cups?', 2, 'Colombia', 'Uzbekistan', 'DR Congo', 'Croatia');
SELECT qv_q5('World Cup 2002-2026', 'Who scored Argentina''s decisive shoot-out penalty in the 2022 final?', 3, 'Leandro Paredes', 'Paulo Dybala', 'Gonzalo Montiel', 'Lautaro Martínez');
SELECT qv_q5('World Cup 2002-2026', 'Which team beat eventual champions Argentina in the 2022 group stage?', 1, 'Saudi Arabia', 'Mexico', 'Poland', 'Australia');
SELECT qv_q5('World Cup 2002-2026', 'Which team became the first African World Cup semi-finalist in 2022?', 4, 'Senegal', 'Ghana', 'Cameroon', 'Morocco');
SELECT qv_q5('World Cup 2002-2026', 'Who won the Golden Ball at the 2018 World Cup?', 2, 'Antoine Griezmann', 'Luka Modrić', 'Eden Hazard', 'Kylian Mbappé');
SELECT qv_q5('World Cup 2002-2026', 'Which team beat Germany 2-0 to knock them out of the 2018 World Cup?', 3, 'Mexico', 'Sweden', 'South Korea', 'Japan');
SELECT qv_q5('World Cup 2002-2026', 'Who won the Golden Boot at the 2014 World Cup?', 1, 'James Rodríguez', 'Thomas Müller', 'Neymar', 'Lionel Messi');
SELECT qv_q5('World Cup 2002-2026', 'Who assisted Mario Götze''s winning goal in the 2014 final?', 4, 'Toni Kroos', 'Thomas Müller', 'Mesut Özil', 'André Schürrle');
SELECT qv_q5('World Cup 2002-2026', 'Who won the Golden Ball at the 2010 World Cup?', 2, 'Andrés Iniesta', 'Diego Forlán', 'Wesley Sneijder', 'David Villa');
SELECT qv_q5('World Cup 2002-2026', 'Who scored Italy''s winning penalty in the 2006 final shoot-out?', 3, 'Andrea Pirlo', 'Alessandro Del Piero', 'Fabio Grosso', 'Daniele De Rossi');
SELECT qv_q5('World Cup 2002-2026', 'Who scored both goals in the 2002 World Cup final?', 1, 'Ronaldo', 'Rivaldo', 'Ronaldinho', 'Miroslav Klose');

-- ---------------------------------------------------------------- CLUBS
SELECT qv_q5('Champions League & Clubs', 'Which club did PSG beat on penalties in the 2026 Champions League final?', 3, 'Bayern Munich', 'Barcelona', 'Arsenal', 'Real Madrid');
SELECT qv_q5('Champions League & Clubs', 'Who scored Arsenal''s goal in the 2026 Champions League final?', 1, 'Kai Havertz', 'Bukayo Saka', 'Viktor Gyökeres', 'Martin Ødegaard');
SELECT qv_q5('Champions League & Clubs', 'By what score did PSG beat Inter in the 2025 Champions League final?', 4, '2-0', '3-1', '4-0', '5-0');
SELECT qv_q5('Champions League & Clubs', 'Who scored twice for PSG in the 2025 Champions League final?', 2, 'Ousmane Dembélé', 'Désiré Doué', 'Khvicha Kvaratskhelia', 'Achraf Hakimi');
SELECT qv_q5('Champions League & Clubs', 'Who opened the scoring for Real Madrid in the 2024 final against Dortmund?', 3, 'Vinícius Júnior', 'Jude Bellingham', 'Dani Carvajal', 'Joselu');
SELECT qv_q5('Champions League & Clubs', 'Which coach led Bayer Leverkusen to an unbeaten Bundesliga title in 2023-24?', 1, 'Xabi Alonso', 'Julian Nagelsmann', 'Gerardo Seoane', 'Thomas Tuchel');
SELECT qv_q5('Champions League & Clubs', 'Who scored Manchester City''s winner in the 2023 Champions League final?', 4, 'Erling Haaland', 'Kevin De Bruyne', 'Bernardo Silva', 'Rodri');
SELECT qv_q5('Champions League & Clubs', 'Who scored the only goal of the 2021 Champions League final?', 2, 'Mason Mount', 'Kai Havertz', 'Timo Werner', 'Christian Pulisic');
SELECT qv_q5('Champions League & Clubs', 'Who scored Bayern''s winner against PSG in the 2020 final?', 3, 'Robert Lewandowski', 'Serge Gnabry', 'Kingsley Coman', 'Thomas Müller');
SELECT qv_q5('Champions League & Clubs', 'Who scored from the quick corner in Liverpool''s 4-0 win over Barcelona in 2019?', 1, 'Divock Origi', 'Georginio Wijnaldum', 'Sadio Mané', 'Xherdan Shaqiri');
SELECT qv_q5('Champions League & Clubs', 'Who scored an overhead kick in the 2018 Champions League final?', 4, 'Cristiano Ronaldo', 'Karim Benzema', 'Sadio Mané', 'Gareth Bale');
SELECT qv_q5('Champions League & Clubs', 'Who scored the last goal of Barcelona''s 6-1 comeback against PSG in 2017?', 2, 'Neymar', 'Sergi Roberto', 'Luis Suárez', 'Gerard Piqué');
SELECT qv_q5('Champions League & Clubs', 'Which manager won the Premier League with Leicester City in 2016?', 3, 'Nigel Pearson', 'Brendan Rodgers', 'Claudio Ranieri', 'Craig Shakespeare');
SELECT qv_q5('Champions League & Clubs', 'Who scored Real Madrid''s 93rd-minute equaliser in the 2014 final?', 1, 'Sergio Ramos', 'Gareth Bale', 'Marcelo', 'Cristiano Ronaldo');
SELECT qv_q5('Champions League & Clubs', 'Who scored both of Inter''s goals in the 2010 Champions League final?', 4, 'Samuel Eto''o', 'Wesley Sneijder', 'Goran Pandev', 'Diego Milito');

-- ---------------------------------------------------------------- STARS
SELECT qv_q5('Modern Football Stars', 'Who won the men''s Ballon d''Or in 2026?', 2, 'Kylian Mbappé', 'Harry Kane', 'Lamine Yamal', 'Rodri');
SELECT qv_q5('Modern Football Stars', 'Who won the men''s Ballon d''Or in 2025?', 4, 'Lamine Yamal', 'Vitinha', 'Raphinha', 'Ousmane Dembélé');
SELECT qv_q5('Modern Football Stars', 'Who won the men''s Ballon d''Or in 2024?', 1, 'Rodri', 'Vinícius Júnior', 'Jude Bellingham', 'Dani Carvajal');
SELECT qv_q5('Modern Football Stars', 'Abdukodir Khusanov joined Manchester City in 2025 from which club?', 3, 'Lille', 'Monaco', 'Lens', 'Rennes');
SELECT qv_q5('Modern Football Stars', 'Which Turkish club did Eldor Shomurodov join from Roma in 2025?', 2, 'Galatasaray', 'İstanbul Başakşehir', 'Trabzonspor', 'Beşiktaş');
SELECT qv_q5('Modern Football Stars', 'Who scored Spain''s winner in the Euro 2024 final against England?', 4, 'Nico Williams', 'Álvaro Morata', 'Dani Olmo', 'Mikel Oyarzabal');
SELECT qv_q5('Modern Football Stars', 'Against which team did 16-year-old Lamine Yamal score at Euro 2024?', 1, 'France', 'Germany', 'England', 'Italy');
SELECT qv_q5('Modern Football Stars', 'How many Premier League goals did Erling Haaland score in 2022-23?', 3, '32', '34', '36', '38');
SELECT qv_q5('Modern Football Stars', 'Who was named Player of the Tournament at Euro 2020?', 2, 'Leonardo Bonucci', 'Gianluigi Donnarumma', 'Jorginho', 'Harry Kane');
SELECT qv_q5('Modern Football Stars', 'What fee did PSG pay for Neymar in 2017?', 4, '€180 million', '€198 million', '€210 million', '€222 million');
SELECT qv_q5('Modern Football Stars', 'Who scored Portugal''s winning goal in the Euro 2016 final?', 1, 'Éder', 'Nani', 'Cristiano Ronaldo', 'Ricardo Quaresma');
SELECT qv_q5('Modern Football Stars', 'How many goals did Lionel Messi score in the calendar year 2012?', 3, '73', '85', '91', '96');
SELECT qv_q5('Modern Football Stars', 'Who won the Ballon d''Or in 2007, just before the Messi-Ronaldo era?', 2, 'Ronaldinho', 'Kaká', 'Thierry Henry', 'Andriy Shevchenko');
SELECT qv_q5('Modern Football Stars', 'Which defender won the Ballon d''Or in 2006?', 4, 'Paolo Maldini', 'John Terry', 'Alessandro Nesta', 'Fabio Cannavaro');
SELECT qv_q5('Modern Football Stars', 'Who scored Greece''s winning goal in the Euro 2004 final?', 1, 'Angelos Charisteas', 'Theodoros Zagorakis', 'Traianos Dellas', 'Giorgos Karagounis');

DROP FUNCTION qv_q5(VARCHAR, VARCHAR, INT, VARCHAR, VARCHAR, VARCHAR, VARCHAR);
