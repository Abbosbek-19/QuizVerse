-- =====================================================================
--  QuizVerse extra quizzes  —  V3
--  Two football quizzes and two history quizzes (7 questions each).
--  IDs are generated, so this is safe on databases with user-made quizzes.
-- =====================================================================

INSERT INTO quizzes (title, description, category, difficulty, author_id)
SELECT v.title, v.description, v.category, v.difficulty, u.id
FROM (VALUES
    ('Football Basics',           'Rules, cards and famous grounds of the beautiful game.', 'SPORTS',  'EASY'),
    ('World Cup Stories',         'Unforgettable moments from football''s biggest stage.',  'SPORTS',  'MEDIUM'),
    ('Ancient World',             'Pharaohs, philosophers and conquerors.',                 'HISTORY', 'EASY'),
    ('Central Asia Through Time', 'Scholars, empires and battles of the Silk Road lands.',  'HISTORY', 'MEDIUM')
) AS v (title, description, category, difficulty)
JOIN users u ON u.username = 'admin';

-- Helper used only by this migration: adds a question to the admin's newest quiz with that title (p_correct = 1..4).
CREATE FUNCTION qv_q3(p_title VARCHAR, p_text VARCHAR, p_correct INT,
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

-- ---------------------------------------------------------------- FOOTBALL
SELECT qv_q3('Football Basics', 'How long is a standard football match, excluding stoppage time?', 3, '60 minutes', '80 minutes', '90 minutes', '120 minutes');
SELECT qv_q3('Football Basics', 'Which card means a player is sent off?', 1, 'Red', 'Yellow', 'Blue', 'Green');
SELECT qv_q3('Football Basics', 'How far is the penalty spot from the goal line?', 2, '9 m', '11 m', '13 m', '16 m');
SELECT qv_q3('Football Basics', 'Which player may handle the ball inside their own penalty area?', 4, 'Captain', 'Sweeper', 'Striker', 'Goalkeeper');
SELECT qv_q3('Football Basics', 'How many goals does a player score for a hat-trick?', 2, '2', '3', '4', '5');
SELECT qv_q3('Football Basics', 'From which restart can a player receive the ball directly without being offside?', 3, 'Direct free kick', 'Indirect free kick', 'Throw-in', 'Dropped ball');
SELECT qv_q3('Football Basics', 'Camp Nou is the home stadium of which club?', 1, 'FC Barcelona', 'Real Madrid', 'Valencia', 'Sevilla');

SELECT qv_q3('World Cup Stories', 'Who scored the "Hand of God" goal in 1986?', 2, 'Pelé', 'Diego Maradona', 'Zico', 'Michel Platini');
SELECT qv_q3('World Cup Stories', 'How many goals did Just Fontaine score at the 1958 World Cup?', 4, '8', '10', '11', '13');
SELECT qv_q3('World Cup Stories', 'Which team won the 2022 World Cup final on penalties?', 1, 'Argentina', 'France', 'Croatia', 'Brazil');
SELECT qv_q3('World Cup Stories', 'Which was the first African country to host the World Cup?', 3, 'Egypt', 'Morocco', 'South Africa', 'Nigeria');
SELECT qv_q3('World Cup Stories', 'Which team beat Brazil 7-1 in the 2014 semi-final?', 2, 'Netherlands', 'Germany', 'Argentina', 'Spain');
SELECT qv_q3('World Cup Stories', 'Which Italian player did Zinedine Zidane headbutt in the 2006 final?', 4, 'Fabio Cannavaro', 'Gennaro Gattuso', 'Andrea Pirlo', 'Marco Materazzi');
SELECT qv_q3('World Cup Stories', 'For which World Cup did Uzbekistan qualify for the first time?', 3, '2014', '2018', '2026', '2006');

-- ---------------------------------------------------------------- HISTORY
SELECT qv_q3('Ancient World', 'Which Egyptian queen was allied with Julius Caesar and Mark Antony?', 2, 'Nefertiti', 'Cleopatra', 'Hatshepsut', 'Nefertari');
SELECT qv_q3('Ancient World', 'What is the picture-based writing of ancient Egypt called?', 1, 'Hieroglyphs', 'Runes', 'Cuneiform', 'Latin script');
SELECT qv_q3('Ancient World', 'Which Macedonian king conquered the Persian Empire?', 3, 'Philip II', 'Leonidas', 'Alexander the Great', 'Pericles');
SELECT qv_q3('Ancient World', 'Which Greek city is known as the birthplace of democracy?', 4, 'Sparta', 'Corinth', 'Thebes', 'Athens');
SELECT qv_q3('Ancient World', 'Which volcano buried Pompeii in 79 AD?', 2, 'Etna', 'Vesuvius', 'Stromboli', 'Santorini');
SELECT qv_q3('Ancient World', 'Which Carthaginian general crossed the Alps with war elephants?', 1, 'Hannibal', 'Scipio', 'Spartacus', 'Pyrrhus');
SELECT qv_q3('Ancient World', 'Mesopotamia lay between the Tigris and which other river?', 3, 'Nile', 'Indus', 'Euphrates', 'Jordan');

SELECT qv_q3('Central Asia Through Time', 'Which city did Amir Timur make the capital of his empire?', 2, 'Bukhara', 'Samarkand', 'Khiva', 'Merv');
SELECT qv_q3('Central Asia Through Time', 'The word "algorithm" comes from the name of which scholar?', 1, 'Al-Khwarizmi', 'Al-Biruni', 'Al-Farabi', 'Ibn Sina');
SELECT qv_q3('Central Asia Through Time', 'Who wrote "The Canon of Medicine"?', 4, 'Al-Biruni', 'Ulugh Beg', 'Alisher Navoi', 'Ibn Sina (Avicenna)');
SELECT qv_q3('Central Asia Through Time', 'Which empire did Babur, born in Andijan, found in India?', 3, 'Maurya Empire', 'Delhi Sultanate', 'Mughal Empire', 'Maratha Empire');
SELECT qv_q3('Central Asia Through Time', 'Which Ottoman sultan did Timur defeat at the Battle of Ankara in 1402?', 2, 'Mehmed II', 'Bayezid I', 'Murad I', 'Selim I');
SELECT qv_q3('Central Asia Through Time', 'Which Khwarazmian ruler fought Genghis Khan at the Battle of the Indus in 1221?', 1, 'Jalal ad-Din Manguberdi', 'Muhammad II', 'Ahmad Sanjar', 'Ismail Samani');
SELECT qv_q3('Central Asia Through Time', 'In which year did Uzbekistan declare independence?', 3, '1989', '1990', '1991', '1993');

DROP FUNCTION qv_q3(VARCHAR, VARCHAR, INT, VARCHAR, VARCHAR, VARCHAR, VARCHAR);
