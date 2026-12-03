-- =====================================================================
--  QuizVerse sample data  —  V2
--  Demo accounts (password for all players: password123, admin: admin123)
-- =====================================================================

INSERT INTO users (id, username, email, password_hash, display_name, bio, avatar_color, role, created_at) VALUES
 (1, 'admin',   'admin@quizverse.local',   '$2a$10$mmhu/.UVwg.pqhS73kdXXet2ste3wTUarXVaHXA4yW6NIPrsMWawG', 'QuizVerse Team', 'Official QuizVerse quizzes.', '#8b5cf6', 'ADMIN', now() - interval '30 days'),
 (2, 'alice',   'alice@quizverse.local',   '$2a$10$6n5kJF6FirnON8qNMHM6Ve.ECsLMehtUBVW5p4YSP3x61ts/n39Vu', 'Alice Johnson',  'Geography nerd and speed runner.', '#ec4899', 'USER', now() - interval '20 days'),
 (3, 'bob',     'bob@quizverse.local',     '$2a$10$6n5kJF6FirnON8qNMHM6Ve.ECsLMehtUBVW5p4YSP3x61ts/n39Vu', 'Bob Smith',      'History buff.', '#22d3ee', 'USER', now() - interval '18 days'),
 (4, 'charlie', 'charlie@quizverse.local', '$2a$10$6n5kJF6FirnON8qNMHM6Ve.ECsLMehtUBVW5p4YSP3x61ts/n39Vu', 'Charlie Kim',    'Sports trivia all day.', '#10b981', 'USER', now() - interval '15 days'),
 (5, 'diana',   'diana@quizverse.local',   '$2a$10$6n5kJF6FirnON8qNMHM6Ve.ECsLMehtUBVW5p4YSP3x61ts/n39Vu', 'Diana Lopez',    'Tech lover. Hard mode only.', '#f59e0b', 'USER', now() - interval '12 days'),
 (6, 'ethan',   'ethan@quizverse.local',   '$2a$10$6n5kJF6FirnON8qNMHM6Ve.ECsLMehtUBVW5p4YSP3x61ts/n39Vu', 'Ethan Brooks',   NULL, '#6366f1', 'USER', now() - interval '7 days');

INSERT INTO quizzes (id, title, description, category, difficulty, is_public, featured, author_id, created_at, updated_at) VALUES
 (1,  'Science Starter',        'Planets, plants and the human body - a gentle warm-up.',          'SCIENCE',       'EASY',   TRUE, FALSE, 1, now() - interval '29 days', now() - interval '29 days'),
 (2,  'Lab Coat Challenge',     'Atoms, cells and the laws that run the universe.',                'SCIENCE',       'MEDIUM', TRUE, TRUE,  1, now() - interval '29 days', now() - interval '29 days'),
 (3,  'Quantum Leap',           'Only true scientists survive this one.',                           'SCIENCE',       'HARD',   TRUE, FALSE, 1, now() - interval '28 days', now() - interval '28 days'),
 (4,  'History 101',            'Famous people and moments everyone should know.',                 'HISTORY',       'EASY',   TRUE, FALSE, 1, now() - interval '28 days', now() - interval '28 days'),
 (5,  'Empires & Revolutions',  'From the Silk Road to the fall of the Berlin Wall.',              'HISTORY',       'MEDIUM', TRUE, TRUE,  3, now() - interval '17 days', now() - interval '17 days'),
 (6,  'Chronicles Master',      'Deep cuts from ancient and medieval history.',                    'HISTORY',       'HARD',   TRUE, FALSE, 1, now() - interval '27 days', now() - interval '27 days'),
 (7,  'World Explorer',         'Oceans, continents and capital cities.',                          'GEOGRAPHY',     'EASY',   TRUE, TRUE,  2, now() - interval '19 days', now() - interval '19 days'),
 (8,  'Capitals & Borders',     'How well do you know the map?',                                   'GEOGRAPHY',     'MEDIUM', TRUE, FALSE, 1, now() - interval '26 days', now() - interval '26 days'),
 (9,  'Cartographer''s Trial',  'Tricky geography for seasoned travellers.',                        'GEOGRAPHY',     'HARD',   TRUE, FALSE, 1, now() - interval '26 days', now() - interval '26 days'),
 (10, 'Tech Basics',            'Everyday computing terms and gadgets.',                           'TECHNOLOGY',    'EASY',   TRUE, FALSE, 1, now() - interval '25 days', now() - interval '25 days'),
 (11, 'Code & Circuits',        'Web, networks and programming fundamentals.',                     'TECHNOLOGY',    'MEDIUM', TRUE, FALSE, 1, now() - interval '25 days', now() - interval '25 days'),
 (12, 'Java Deep Dive',         'Collections, concurrency and design patterns.',                   'TECHNOLOGY',    'HARD',   TRUE, TRUE,  5, now() - interval '11 days', now() - interval '11 days'),
 (13, 'Sports Fan',             'Balls, rings and finish lines.',                                  'SPORTS',        'EASY',   TRUE, FALSE, 1, now() - interval '24 days', now() - interval '24 days'),
 (14, 'Champions League',       'Tournaments, trophies and famous venues.',                        'SPORTS',        'MEDIUM', TRUE, TRUE,  4, now() - interval '14 days', now() - interval '14 days'),
 (15, 'Record Breakers',        'World records and sporting legends.',                             'SPORTS',        'HARD',   TRUE, FALSE, 1, now() - interval '24 days', now() - interval '24 days'),
 (16, 'Pop Culture Mix',        'Movies, music and heroes everyone knows.',                        'ENTERTAINMENT', 'EASY',   TRUE, FALSE, 1, now() - interval '23 days', now() - interval '23 days'),
 (17, 'Silver Screen',          'Directors, actors and Oscar history.',                            'ENTERTAINMENT', 'MEDIUM', TRUE, TRUE,  1, now() - interval '23 days', now() - interval '23 days'),
 (18, 'Music Legends',          'Composers, bands and music theory.',                              'ENTERTAINMENT', 'HARD',   TRUE, FALSE, 1, now() - interval '22 days', now() - interval '22 days');

-- Helper used only by this migration: inserts a question with four options (p_correct = 1..4).
CREATE FUNCTION qv_q(p_quiz BIGINT, p_text VARCHAR, p_correct INT,
                     a VARCHAR, b VARCHAR, c VARCHAR, d VARCHAR) RETURNS VOID AS $$
DECLARE
    v_id  BIGINT;
    v_pos INT;
BEGIN
    SELECT count(*) INTO v_pos FROM questions WHERE quiz_id = p_quiz;
    INSERT INTO questions (quiz_id, text, position) VALUES (p_quiz, p_text, v_pos) RETURNING id INTO v_id;
    INSERT INTO answer_options (question_id, text, correct, position) VALUES
        (v_id, a, p_correct = 1, 0),
        (v_id, b, p_correct = 2, 1),
        (v_id, c, p_correct = 3, 2),
        (v_id, d, p_correct = 4, 3);
END;
$$ LANGUAGE plpgsql;

-- ---------------------------------------------------------------- SCIENCE
SELECT qv_q(1, 'Which planet is known as the Red Planet?', 1, 'Mars', 'Venus', 'Jupiter', 'Saturn');
SELECT qv_q(1, 'Which gas do plants absorb from the air for photosynthesis?', 2, 'Oxygen', 'Carbon dioxide', 'Nitrogen', 'Helium');
SELECT qv_q(1, 'What is the chemical formula for water?', 1, 'H2O', 'CO2', 'O2', 'NaCl');
SELECT qv_q(1, 'How many legs does an insect have?', 3, 'Four', 'Eight', 'Six', 'Ten');
SELECT qv_q(1, 'What is the largest organ of the human body?', 4, 'Heart', 'Liver', 'Brain', 'Skin');
SELECT qv_q(1, 'At sea level, at what temperature does water boil?', 2, '90 °C', '100 °C', '110 °C', '120 °C');
SELECT qv_q(1, 'Which star is at the centre of our solar system?', 3, 'Sirius', 'Polaris', 'The Sun', 'Alpha Centauri');

SELECT qv_q(2, 'What is the atomic number of carbon?', 1, '6', '8', '12', '14');
SELECT qv_q(2, 'Which part of a cell contains most of its genetic material?', 2, 'Ribosome', 'Nucleus', 'Cell membrane', 'Cytoplasm');
SELECT qv_q(2, 'What is the approximate speed of light in a vacuum?', 1, '300,000 km/s', '150,000 km/s', '30,000 km/s', '3,000,000 km/s');
SELECT qv_q(2, 'Which blood cells help the body fight infection?', 3, 'Red blood cells', 'Platelets', 'White blood cells', 'Nerve cells');
SELECT qv_q(2, 'What is the most abundant gas in Earth''s atmosphere?', 4, 'Oxygen', 'Argon', 'Carbon dioxide', 'Nitrogen');
SELECT qv_q(2, 'Which scientist formulated the three laws of motion?', 2, 'Albert Einstein', 'Isaac Newton', 'Galileo Galilei', 'Niels Bohr');
SELECT qv_q(2, 'What is the hardest naturally occurring substance?', 2, 'Quartz', 'Diamond', 'Granite', 'Topaz');

SELECT qv_q(3, 'Which subatomic particle has no electric charge?', 3, 'Proton', 'Electron', 'Neutron', 'Positron');
SELECT qv_q(3, 'What is the SI unit of electrical resistance?', 3, 'Volt', 'Ampere', 'Ohm', 'Watt');
SELECT qv_q(3, 'Which element has the highest electronegativity?', 2, 'Oxygen', 'Fluorine', 'Chlorine', 'Nitrogen');
SELECT qv_q(3, 'What is the approximate value of Avogadro''s number?', 1, '6.022 × 10^23', '3.00 × 10^8', '1.602 × 10^-19', '9.81 × 10^2');
SELECT qv_q(3, 'Which organelle is known as the powerhouse of the cell?', 3, 'Golgi apparatus', 'Lysosome', 'Mitochondrion', 'Endoplasmic reticulum');
SELECT qv_q(3, 'What is the approximate half-life of carbon-14?', 2, '570 years', '5,730 years', '57,300 years', '573,000 years');
SELECT qv_q(3, 'Which planet has the shortest day (fastest rotation)?', 3, 'Earth', 'Saturn', 'Jupiter', 'Neptune');

-- ---------------------------------------------------------------- HISTORY
SELECT qv_q(4, 'Who was the first President of the United States?', 2, 'Abraham Lincoln', 'George Washington', 'Thomas Jefferson', 'John Adams');
SELECT qv_q(4, 'In which country are the ancient pyramids of Giza?', 2, 'Mexico', 'Egypt', 'Peru', 'Iraq');
SELECT qv_q(4, 'In which year did World War II end?', 3, '1918', '1939', '1945', '1950');
SELECT qv_q(4, 'Which ancient civilisation built the Colosseum?', 2, 'Greeks', 'Romans', 'Egyptians', 'Persians');
SELECT qv_q(4, 'Who was the first person to walk on the Moon?', 3, 'Yuri Gagarin', 'Buzz Aldrin', 'Neil Armstrong', 'John Glenn');
SELECT qv_q(4, 'The Great Wall is located in which country?', 3, 'India', 'Japan', 'China', 'Mongolia');
SELECT qv_q(4, 'Which ship sank in 1912 after hitting an iceberg?', 2, 'Lusitania', 'Titanic', 'Britannic', 'Queen Mary');

SELECT qv_q(5, 'In which year did the Berlin Wall fall?', 2, '1987', '1989', '1991', '1993');
SELECT qv_q(5, 'Who founded the Mongol Empire?', 2, 'Kublai Khan', 'Genghis Khan', 'Timur', 'Attila');
SELECT qv_q(5, 'In which year did the French Revolution begin?', 2, '1776', '1789', '1804', '1815');
SELECT qv_q(5, 'Suleiman the Magnificent ruled which empire?', 1, 'Ottoman Empire', 'Mughal Empire', 'Safavid Empire', 'Byzantine Empire');
SELECT qv_q(5, 'Who painted the ceiling of the Sistine Chapel?', 3, 'Leonardo da Vinci', 'Raphael', 'Michelangelo', 'Donatello');
SELECT qv_q(5, 'Samarkand, a key city on the Silk Road, is in which modern country?', 2, 'Kazakhstan', 'Uzbekistan', 'Turkmenistan', 'Iran');
SELECT qv_q(5, 'Which charter, signed in 1215, limited the power of the English king?', 1, 'Magna Carta', 'Bill of Rights', 'Domesday Book', 'Act of Union');

SELECT qv_q(6, 'Who was the Byzantine emperor when Constantinople fell in 1453?', 2, 'Justinian I', 'Constantine XI', 'Basil II', 'Alexios I');
SELECT qv_q(6, 'The Peace of Westphalia (1648) ended which war?', 2, 'Hundred Years'' War', 'Thirty Years'' War', 'Seven Years'' War', 'Wars of the Roses');
SELECT qv_q(6, 'Who founded the Timurid Empire?', 2, 'Babur', 'Amir Timur', 'Ulugh Beg', 'Shah Abbas');
SELECT qv_q(6, 'In which year was the Battle of Hastings fought?', 1, '1066', '1088', '1215', '1314');
SELECT qv_q(6, 'Who was the first emperor of a unified China?', 2, 'Liu Bang', 'Qin Shi Huang', 'Kublai Khan', 'Emperor Wu');
SELECT qv_q(6, 'Which civilisation developed cuneiform writing?', 1, 'Sumerians', 'Egyptians', 'Phoenicians', 'Minoans');
SELECT qv_q(6, 'Ulugh Beg built his famous observatory in which city?', 2, 'Bukhara', 'Samarkand', 'Baghdad', 'Isfahan');

-- ---------------------------------------------------------------- GEOGRAPHY
SELECT qv_q(7, 'What is the largest ocean on Earth?', 3, 'Atlantic', 'Indian', 'Pacific', 'Arctic');
SELECT qv_q(7, 'On which continent is Brazil?', 2, 'Africa', 'South America', 'Europe', 'Asia');
SELECT qv_q(7, 'What is the capital of France?', 3, 'Lyon', 'Marseille', 'Paris', 'Nice');
SELECT qv_q(7, 'Which is the longest river in Africa?', 3, 'Congo', 'Niger', 'Nile', 'Zambezi');
SELECT qv_q(7, 'Mount Everest is part of which mountain range?', 3, 'Alps', 'Andes', 'Himalayas', 'Rockies');
SELECT qv_q(7, 'Which country has the largest land area?', 4, 'Canada', 'China', 'United States', 'Russia');
SELECT qv_q(7, 'What is the capital of Japan?', 3, 'Osaka', 'Kyoto', 'Tokyo', 'Hiroshima');

SELECT qv_q(8, 'What is the capital of Australia?', 3, 'Sydney', 'Melbourne', 'Canberra', 'Perth');
SELECT qv_q(8, 'What is the capital of Canada?', 2, 'Toronto', 'Ottawa', 'Vancouver', 'Montreal');
SELECT qv_q(8, 'Which is the largest hot desert in the world?', 3, 'Gobi', 'Kalahari', 'Sahara', 'Arabian');
SELECT qv_q(8, 'Which river flows through Baghdad?', 2, 'Euphrates', 'Tigris', 'Jordan', 'Nile');
SELECT qv_q(8, 'What is the capital of Uzbekistan?', 3, 'Samarkand', 'Bukhara', 'Tashkent', 'Namangan');
SELECT qv_q(8, 'The Atacama Desert is mostly in which country?', 2, 'Peru', 'Chile', 'Argentina', 'Bolivia');
SELECT qv_q(8, 'Lake Baikal, the deepest lake in the world, is in which country?', 3, 'Mongolia', 'Kazakhstan', 'Russia', 'China');

SELECT qv_q(9, 'Which country has the most natural lakes?', 2, 'Russia', 'Canada', 'Finland', 'United States');
SELECT qv_q(9, 'What is the capital of Kazakhstan?', 2, 'Almaty', 'Astana', 'Shymkent', 'Karaganda');
SELECT qv_q(9, 'Which are the world''s only two doubly landlocked countries?', 1, 'Uzbekistan and Liechtenstein', 'Mongolia and Bolivia', 'Nepal and Bhutan', 'Switzerland and Austria');
SELECT qv_q(9, 'What is the smallest country in Africa by land area?', 2, 'Gambia', 'Seychelles', 'Djibouti', 'Eswatini');
SELECT qv_q(9, 'The Strait of Gibraltar connects the Atlantic Ocean with which sea?', 2, 'Red Sea', 'Mediterranean Sea', 'Black Sea', 'Caspian Sea');
SELECT qv_q(9, 'Which African country was formerly known as Abyssinia?', 2, 'Eritrea', 'Ethiopia', 'Somalia', 'Sudan');
SELECT qv_q(9, 'What is the highest mountain in South America?', 2, 'Chimborazo', 'Aconcagua', 'Huascarán', 'Ojos del Salado');

-- ---------------------------------------------------------------- TECHNOLOGY
SELECT qv_q(10, 'What does "CPU" stand for?', 1, 'Central Processing Unit', 'Computer Personal Unit', 'Central Program Utility', 'Core Power Unit');
SELECT qv_q(10, 'Which company makes the iPhone?', 3, 'Samsung', 'Google', 'Apple', 'Nokia');
SELECT qv_q(10, 'What does "WWW" stand for?', 1, 'World Wide Web', 'Wide World Web', 'Web World Wide', 'World Web Wire');
SELECT qv_q(10, 'Which of these is a web browser?', 2, 'Excel', 'Firefox', 'Photoshop', 'Windows');
SELECT qv_q(10, 'How many bits are in one byte?', 2, '4', '8', '16', '32');
SELECT qv_q(10, 'What does "RAM" stand for?', 2, 'Read Access Memory', 'Random Access Memory', 'Rapid Action Memory', 'Run Any Module');
SELECT qv_q(10, 'Which shortcut usually copies text on Windows?', 3, 'Ctrl + V', 'Ctrl + X', 'Ctrl + C', 'Ctrl + Z');

SELECT qv_q(11, 'Which language is mainly used to style web pages?', 2, 'HTML', 'CSS', 'SQL', 'Python');
SELECT qv_q(11, 'What does "HTTP" stand for?', 1, 'HyperText Transfer Protocol', 'High Transfer Text Protocol', 'Hyperlink Text Transport Program', 'Host Transfer Text Process');
SELECT qv_q(11, 'Which data structure is First-In-First-Out?', 2, 'Stack', 'Queue', 'Tree', 'Graph');
SELECT qv_q(11, 'What is the default port for HTTPS?', 3, '21', '80', '443', '8080');
SELECT qv_q(11, 'Who is credited with inventing the World Wide Web?', 2, 'Bill Gates', 'Tim Berners-Lee', 'Steve Jobs', 'Alan Turing');
SELECT qv_q(11, 'Which SQL command retrieves data from a table?', 2, 'GET', 'SELECT', 'FETCH', 'READ');
SELECT qv_q(11, 'What is the decimal number 10 in binary?', 1, '1010', '1001', '1100', '1110');

SELECT qv_q(12, 'Which Java keyword prevents a class from being subclassed?', 2, 'static', 'final', 'abstract', 'private');
SELECT qv_q(12, 'Which map allows concurrent access without locking the whole map?', 3, 'HashMap', 'Hashtable', 'ConcurrentHashMap', 'TreeMap');
SELECT qv_q(12, 'What is the time complexity of a lookup in a balanced binary search tree?', 2, 'O(1)', 'O(log n)', 'O(n)', 'O(n log n)');
SELECT qv_q(12, 'Which interface must a resource implement to be used in try-with-resources?', 2, 'Runnable', 'AutoCloseable', 'Iterable', 'Serializable');
SELECT qv_q(12, 'Which design pattern defines a family of interchangeable algorithms?', 3, 'Observer', 'Singleton', 'Strategy', 'Adapter');
SELECT qv_q(12, 'Which ExecutorService method stops accepting new tasks but lets queued tasks finish?', 2, 'awaitTermination()', 'shutdown()', 'cancel()', 'interrupt()');
SELECT qv_q(12, 'Which HTTP status code means "Not Found"?', 3, '200', '301', '404', '500');

-- ---------------------------------------------------------------- SPORTS
SELECT qv_q(13, 'How many players does a football (soccer) team have on the field?', 3, '9', '10', '11', '12');
SELECT qv_q(13, 'In which sport would you perform a slam dunk?', 2, 'Volleyball', 'Basketball', 'Tennis', 'Rugby');
SELECT qv_q(13, 'How many rings are on the Olympic flag?', 2, '4', '5', '6', '7');
SELECT qv_q(13, 'Which sport uses a shuttlecock?', 2, 'Squash', 'Badminton', 'Table tennis', 'Cricket');
SELECT qv_q(13, 'Approximately how long is a marathon?', 2, '21 km', '42 km', '50 km', '100 km');
SELECT qv_q(13, 'In tennis, what is a score of zero called?', 2, 'Nil', 'Love', 'Zero', 'Duck');
SELECT qv_q(13, 'In which country was judo created?', 3, 'China', 'Korea', 'Japan', 'Thailand');

SELECT qv_q(14, 'Which country won the first FIFA World Cup in 1930?', 3, 'Brazil', 'Argentina', 'Uruguay', 'Italy');
SELECT qv_q(14, 'How many Grand Slam tournaments are played in tennis each year?', 2, '3', '4', '5', '6');
SELECT qv_q(14, 'Which city hosted the 2012 Summer Olympics?', 2, 'Beijing', 'London', 'Rio de Janeiro', 'Tokyo');
SELECT qv_q(14, 'How many points is a touchdown worth in American football?', 2, '3', '6', '7', '8');
SELECT qv_q(14, 'Which chess piece can only move diagonally?', 3, 'Rook', 'Knight', 'Bishop', 'King');
SELECT qv_q(14, 'What is the standard maximum break in snooker?', 1, '147', '155', '140', '167');
SELECT qv_q(14, 'In which sport is the Stanley Cup awarded?', 2, 'Basketball', 'Ice hockey', 'Baseball', 'American football');

SELECT qv_q(15, 'Who holds the men''s 100 m world record of 9.58 seconds?', 2, 'Tyson Gay', 'Usain Bolt', 'Yohan Blake', 'Asafa Powell');
SELECT qv_q(15, 'Which nation has won the most FIFA World Cup titles?', 3, 'Germany', 'Italy', 'Brazil', 'Argentina');
SELECT qv_q(15, 'In which year were the first modern Olympic Games held?', 2, '1886', '1896', '1900', '1912');
SELECT qv_q(15, 'How many players per team are in the water in water polo (including the goalkeeper)?', 3, '5', '6', '7', '8');
SELECT qv_q(15, 'Which golfer has won the most men''s major championships?', 2, 'Tiger Woods', 'Jack Nicklaus', 'Arnold Palmer', 'Gary Player');
SELECT qv_q(15, 'How many balls are in a standard over in cricket?', 3, '4', '5', '6', '8');
SELECT qv_q(15, 'Which country hosted the 2018 FIFA World Cup?', 3, 'Brazil', 'Qatar', 'Russia', 'Germany');

-- ---------------------------------------------------------------- ENTERTAINMENT
SELECT qv_q(16, 'Which animated film features a snowman named Olaf?', 2, 'Tangled', 'Frozen', 'Moana', 'Brave');
SELECT qv_q(16, 'How many strings does a standard guitar have?', 3, '4', '5', '6', '7');
SELECT qv_q(16, 'Who wrote the Harry Potter book series?', 2, 'J.R.R. Tolkien', 'J.K. Rowling', 'C.S. Lewis', 'Roald Dahl');
SELECT qv_q(16, 'Which instrument usually has 88 keys?', 2, 'Organ', 'Piano', 'Accordion', 'Harp');
SELECT qv_q(16, 'Which colour do you get by mixing blue and yellow paint?', 3, 'Purple', 'Orange', 'Green', 'Brown');
SELECT qv_q(16, 'Which superhero is known as the "Man of Steel"?', 2, 'Batman', 'Superman', 'Iron Man', 'Spider-Man');
SELECT qv_q(16, 'Hollywood is a neighbourhood of which city?', 2, 'New York', 'Los Angeles', 'Chicago', 'Miami');

SELECT qv_q(17, 'Who directed "Jurassic Park" (1993)?', 2, 'James Cameron', 'Steven Spielberg', 'George Lucas', 'Ridley Scott');
SELECT qv_q(17, 'Which film won the first Academy Award for Best Picture?', 1, 'Wings', 'Sunrise', 'The Jazz Singer', 'Metropolis');
SELECT qv_q(17, 'Which actor played Jack in "Titanic" (1997)?', 2, 'Brad Pitt', 'Leonardo DiCaprio', 'Matt Damon', 'Johnny Depp');
SELECT qv_q(17, '"May the Force be with you" comes from which film series?', 2, 'Star Trek', 'Star Wars', 'Dune', 'The Matrix');
SELECT qv_q(17, 'Which 2009 film is set on the moon Pandora?', 1, 'Avatar', 'Interstellar', 'Gravity', 'Elysium');
SELECT qv_q(17, 'Who composed the score for "The Lord of the Rings" films?', 2, 'Hans Zimmer', 'Howard Shore', 'John Williams', 'Ennio Morricone');
SELECT qv_q(17, 'Which country produces the most feature films each year?', 3, 'United States', 'China', 'India', 'Nigeria');

SELECT qv_q(18, 'Who composed the "Moonlight Sonata"?', 2, 'Mozart', 'Beethoven', 'Chopin', 'Bach');
SELECT qv_q(18, 'How many symphonies did Beethoven complete?', 3, '5', '7', '9', '12');
SELECT qv_q(18, 'Which band released the album "Abbey Road"?', 2, 'The Rolling Stones', 'The Beatles', 'Queen', 'Pink Floyd');
SELECT qv_q(18, 'Freddie Mercury was the lead singer of which band?', 1, 'Queen', 'Aerosmith', 'Led Zeppelin', 'The Who');
SELECT qv_q(18, 'Which singer is known as the "King of Pop"?', 3, 'Elvis Presley', 'Prince', 'Michael Jackson', 'Stevie Wonder');
SELECT qv_q(18, 'How many lines does a standard musical staff have?', 2, '4', '5', '6', '7');
SELECT qv_q(18, 'Who composed the opera "La Traviata"?', 2, 'Puccini', 'Verdi', 'Wagner', 'Rossini');

DROP FUNCTION qv_q(BIGINT, VARCHAR, INT, VARCHAR, VARCHAR, VARCHAR, VARCHAR);

-- ---------------------------------------------------------------- ACHIEVEMENTS
INSERT INTO achievements (id, code, name, description, icon) VALUES
 (1,  'FIRST_GAME',    'First Steps',      'Complete your first game.',                                   'bi-flag'),
 (2,  'TEN_GAMES',     'Regular',          'Play 10 games.',                                              'bi-controller'),
 (3,  'POINTS_5K',     'Point Collector',  'Earn 5,000 points in total.',                                 'bi-coin'),
 (4,  'POINTS_25K',    'High Roller',      'Earn 25,000 points in total.',                                'bi-gem'),
 (5,  'FIRST_WIN',     'Champion',         'Win a multiplayer game.',                                     'bi-trophy'),
 (6,  'FIVE_WINS',     'Unstoppable',      'Win 5 multiplayer games.',                                    'bi-fire'),
 (7,  'SOCIAL_PLAYER', 'Social Butterfly', 'Play 5 multiplayer games.',                                   'bi-people'),
 (8,  'PERFECT_SCORE', 'Flawless',         'Answer every question correctly in a game of 10+ questions.', 'bi-stars'),
 (9,  'HARD_HERO',     'Hard Mode Hero',   'Reach 70% accuracy in a Hard game.',                          'bi-lightning-charge'),
 (10, 'SPEED_DEMON',   'Speed Demon',      'Average under 3 seconds per answer with 80%+ accuracy.',      'bi-speedometer2'),
 (11, 'QUIZ_CREATOR',  'Quiz Maker',       'Create your first quiz.',                                     'bi-pencil-square');

-- ---------------------------------------------------------------- SAMPLE GAME HISTORY
INSERT INTO game_rooms (id, code, host_id, quiz_id, category, difficulty, question_count, max_players, status, created_at, started_at, finished_at) VALUES
 (1, 'DEMO01', 2, NULL, 'GEOGRAPHY',  'MEDIUM', 10, 4, 'FINISHED', now() - interval '5 days',  now() - interval '5 days',  now() - interval '5 days'),
 (2, 'DEMO02', 5, NULL, 'TECHNOLOGY', 'HARD',   10, 4, 'FINISHED', now() - interval '3 days',  now() - interval '3 days',  now() - interval '3 days'),
 (3, 'DEMO03', 3, NULL, NULL,         'MEDIUM', 10, 6, 'FINISHED', now() - interval '2 days',  now() - interval '2 days',  now() - interval '2 days'),
 (4, 'DEMO04', 4, NULL, 'SCIENCE',    'EASY',   10, 2, 'FINISHED', now() - interval '20 hours', now() - interval '20 hours', now() - interval '20 hours');

INSERT INTO room_players (room_id, user_id, joined_at) VALUES
 (1, 2, now() - interval '5 days'), (1, 3, now() - interval '5 days'), (1, 4, now() - interval '5 days'),
 (2, 5, now() - interval '3 days'), (2, 2, now() - interval '3 days'), (2, 6, now() - interval '3 days'),
 (3, 3, now() - interval '2 days'), (3, 5, now() - interval '2 days'), (3, 2, now() - interval '2 days'), (3, 4, now() - interval '2 days'),
 (4, 4, now() - interval '20 hours'), (4, 6, now() - interval '20 hours');

INSERT INTO game_sessions (id, mode, room_id, quiz_id, category, difficulty, question_count, started_at, finished_at) VALUES
 (1,  'SOLO',        NULL, NULL, 'SCIENCE',       'MEDIUM', 10, now() - interval '6 days',  now() - interval '6 days'),
 (2,  'SOLO',        NULL, NULL, 'HISTORY',       'EASY',   10, now() - interval '6 days',  now() - interval '6 days'),
 (3,  'MULTIPLAYER', 1,    NULL, 'GEOGRAPHY',     'MEDIUM', 10, now() - interval '5 days',  now() - interval '5 days'),
 (4,  'MULTIPLAYER', 2,    NULL, 'TECHNOLOGY',    'HARD',   10, now() - interval '3 days',  now() - interval '3 days'),
 (5,  'SOLO',        NULL, NULL, 'SPORTS',        'EASY',   10, now() - interval '3 days',  now() - interval '3 days'),
 (6,  'SOLO',        NULL, NULL, 'ENTERTAINMENT', 'MEDIUM', 15, now() - interval '2 days',  now() - interval '2 days'),
 (7,  'MULTIPLAYER', 3,    NULL, NULL,            'MEDIUM', 10, now() - interval '2 days',  now() - interval '2 days'),
 (8,  'SOLO',        NULL, NULL, 'TECHNOLOGY',    'HARD',   10, now() - interval '1 day',   now() - interval '1 day'),
 (9,  'SOLO',        NULL, NULL, 'GEOGRAPHY',     'HARD',   10, now() - interval '22 hours', now() - interval '22 hours'),
 (10, 'MULTIPLAYER', 4,    NULL, 'SCIENCE',       'EASY',   10, now() - interval '20 hours', now() - interval '20 hours'),
 (11, 'SOLO',        NULL, NULL, 'HISTORY',       'MEDIUM', 10, now() - interval '6 hours',  now() - interval '6 hours'),
 (12, 'SOLO',        NULL, 12,   'TECHNOLOGY',    'HARD',   7,  now() - interval '2 hours',  now() - interval '2 hours');

INSERT INTO game_results (session_id, user_id, score, correct_answers, total_questions, best_streak, avg_response_ms, placement, winner, created_at) VALUES
 (1,  2, 1820,  8, 10,  5, 4200, 1, FALSE, now() - interval '6 days'),
 (2,  3, 1210,  9, 10,  6, 6100, 1, FALSE, now() - interval '6 days'),
 (3,  2, 2140,  9, 10,  7, 3900, 1, TRUE,  now() - interval '5 days'),
 (3,  3, 1680,  7, 10,  4, 5200, 2, FALSE, now() - interval '5 days'),
 (3,  4, 1220,  6, 10,  3, 6400, 3, FALSE, now() - interval '5 days'),
 (4,  5, 3050,  8, 10,  6, 4100, 1, TRUE,  now() - interval '3 days'),
 (4,  2, 2410,  7, 10,  4, 4800, 2, FALSE, now() - interval '3 days'),
 (4,  6,  990,  4, 10,  2, 7300, 3, FALSE, now() - interval '3 days'),
 (5,  4, 1350, 10, 10, 10, 3800, 1, FALSE, now() - interval '3 days'),
 (6,  5, 2300, 12, 15,  7, 5600, 1, FALSE, now() - interval '2 days'),
 (7,  3, 1990,  8, 10,  5, 4400, 1, TRUE,  now() - interval '2 days'),
 (7,  5, 1900,  8, 10,  4, 4700, 2, FALSE, now() - interval '2 days'),
 (7,  2, 1500,  6, 10,  3, 5900, 3, FALSE, now() - interval '2 days'),
 (7,  4,  800,  4, 10,  2, 8100, 4, FALSE, now() - interval '2 days'),
 (8,  6, 2100,  8, 10,  5, 2600, 1, FALSE, now() - interval '1 day'),
 (9,  2, 2650,  8, 10,  6, 3500, 1, FALSE, now() - interval '22 hours'),
 (10, 4, 1400, 10, 10, 10, 4300, 1, TRUE,  now() - interval '20 hours'),
 (10, 6, 1300,  9, 10,  7, 4000, 2, FALSE, now() - interval '20 hours'),
 (11, 5, 1720,  8, 10,  5, 5100, 1, FALSE, now() - interval '6 hours'),
 (12, 3, 1450,  6,  7,  4, 5300, 1, FALSE, now() - interval '2 hours');

INSERT INTO user_achievements (user_id, achievement_id, earned_at) VALUES
 (2, 1, now() - interval '6 days'), (2, 5, now() - interval '5 days'), (2, 3, now() - interval '3 days'), (2, 9, now() - interval '22 hours'),
 (3, 1, now() - interval '6 days'), (3, 5, now() - interval '2 days'), (3, 11, now() - interval '17 days'),
 (4, 1, now() - interval '5 days'), (4, 8, now() - interval '3 days'), (4, 5, now() - interval '20 hours'),
 (5, 1, now() - interval '3 days'), (5, 5, now() - interval '3 days'), (5, 9, now() - interval '3 days'), (5, 3, now() - interval '2 days'), (5, 11, now() - interval '11 days'),
 (6, 1, now() - interval '3 days'), (6, 9, now() - interval '1 day'), (6, 10, now() - interval '1 day'),
 (2, 11, now() - interval '19 days');

-- keep identity sequences ahead of the explicit ids used above
SELECT setval(pg_get_serial_sequence('users', 'id'),         (SELECT MAX(id) FROM users));
SELECT setval(pg_get_serial_sequence('quizzes', 'id'),       (SELECT MAX(id) FROM quizzes));
SELECT setval(pg_get_serial_sequence('achievements', 'id'),  (SELECT MAX(id) FROM achievements));
SELECT setval(pg_get_serial_sequence('game_rooms', 'id'),    (SELECT MAX(id) FROM game_rooms));
SELECT setval(pg_get_serial_sequence('game_sessions', 'id'), (SELECT MAX(id) FROM game_sessions));
