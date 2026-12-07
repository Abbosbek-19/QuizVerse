-- =====================================================================
--  QuizVerse harder football  —  V4
--  Reworks the two V3 football quizzes into HARD ones and adds a third
--  (15 questions each). V3 is already applied, so it must not be edited.
-- =====================================================================

UPDATE quizzes SET title = 'Football Laws & Tactics', difficulty = 'HARD', updated_at = now(),
       description = 'Obscure laws, classic systems and the minds behind them.'
WHERE title = 'Football Basics' AND author_id = (SELECT id FROM users WHERE username = 'admin');

UPDATE quizzes SET difficulty = 'HARD', updated_at = now(),
       description = 'Deep cuts from football''s biggest stage, 1930 to today.'
WHERE title = 'World Cup Stories' AND author_id = (SELECT id FROM users WHERE username = 'admin');

INSERT INTO quizzes (title, description, category, difficulty, author_id)
SELECT 'Club Football Legends', 'European nights, Ballon d''Or winners and club folklore.', 'SPORTS', 'HARD', id
FROM users WHERE username = 'admin';

-- Replace the old, easier questions (answer options are removed by ON DELETE CASCADE).
DELETE FROM questions WHERE quiz_id IN (
    SELECT q.id FROM quizzes q JOIN users u ON u.id = q.author_id
    WHERE u.username = 'admin' AND q.title IN ('Football Laws & Tactics', 'World Cup Stories'));

-- Helper used only by this migration: adds a question to the admin's newest quiz with that title (p_correct = 1..4).
CREATE FUNCTION qv_q4(p_title VARCHAR, p_text VARCHAR, p_correct INT,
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

-- ---------------------------------------------------------------- LAWS & TACTICS
SELECT qv_q4('Football Laws & Tactics', 'What is the distance between the goalposts?', 2, '7.00 m', '7.32 m', '7.50 m', '8.00 m');
SELECT qv_q4('Football Laws & Tactics', 'What is the circumference of a regulation size 5 ball?', 3, '60-62 cm', '64-66 cm', '68-70 cm', '72-74 cm');
SELECT qv_q4('Football Laws & Tactics', 'What is the minimum number of players a team needs for a match to start?', 1, '7', '8', '9', '6');
SELECT qv_q4('Football Laws & Tactics', 'A throw-in goes straight into the opponents'' goal, untouched. What is the restart?', 2, 'Kick-off (goal)', 'Goal kick', 'Retaken throw-in', 'Corner kick');
SELECT qv_q4('Football Laws & Tactics', 'A team kicks its own direct free kick straight into its own goal. What is awarded?', 4, 'Own goal', 'Retaken free kick', 'Dropped ball', 'Corner kick');
SELECT qv_q4('Football Laws & Tactics', 'A penalty hits the post, nobody else touches it, and the kicker scores the rebound. What is the decision?', 3, 'Goal', 'Penalty retaken', 'Indirect free kick to the defenders', 'Goal kick');
SELECT qv_q4('Football Laws & Tactics', 'Under the 2025 law change, what is awarded if a goalkeeper holds the ball for more than eight seconds?', 1, 'Corner kick', 'Indirect free kick', 'Penalty kick', 'Throw-in');
SELECT qv_q4('Football Laws & Tactics', 'What is the radius of the centre circle?', 2, '8.50 m', '9.15 m', '10.00 m', '11.00 m');
SELECT qv_q4('Football Laws & Tactics', 'In which year were goalkeepers banned from handling deliberate back-passes?', 3, '1986', '1990', '1992', '1996');
SELECT qv_q4('Football Laws & Tactics', 'Which coach led the Netherlands'' "Total Football" side at the 1974 World Cup?', 4, 'Johan Cruyff', 'Ernst Happel', 'Louis van Gaal', 'Rinus Michels');
SELECT qv_q4('Football Laws & Tactics', 'Which coach made catenaccio famous with Inter Milan in the 1960s?', 1, 'Helenio Herrera', 'Nereo Rocco', 'Giovanni Trapattoni', 'Enzo Bearzot');
SELECT qv_q4('Football Laws & Tactics', 'Which manager introduced the WM formation at Arsenal?', 2, 'Matt Busby', 'Herbert Chapman', 'Bill Shankly', 'Bertie Mee');
SELECT qv_q4('Football Laws & Tactics', 'Which deep-lying Hungarian forward scored a hat-trick in the 6-3 win over England in 1953?', 3, 'Sándor Kocsis', 'Zoltán Czibor', 'Nándor Hidegkuti', 'József Bozsik');
SELECT qv_q4('Football Laws & Tactics', 'Which coach won back-to-back European Cups with AC Milan in 1989 and 1990?', 4, 'Fabio Capello', 'Carlo Ancelotti', 'Nils Liedholm', 'Arrigo Sacchi');
SELECT qv_q4('Football Laws & Tactics', 'Which French midfielder gave his name to the deep ball-winning role in front of the defence?', 1, 'Claude Makélélé', 'Patrick Vieira', 'Didier Deschamps', 'Emmanuel Petit');

-- ---------------------------------------------------------------- WORLD CUP
SELECT qv_q4('World Cup Stories', 'Who scored the first goal in World Cup history?', 2, 'Guillermo Stábile', 'Lucien Laurent', 'Bert Patenaude', 'Héctor Castro');
SELECT qv_q4('World Cup Stories', 'Who scored Uruguay''s winning goal against Brazil at the Maracanã in 1950?', 3, 'Juan Schiaffino', 'Obdulio Varela', 'Alcides Ghiggia', 'Óscar Míguez');
SELECT qv_q4('World Cup Stories', 'Which team lost the 1954 final, known as the "Miracle of Bern"?', 1, 'Hungary', 'Austria', 'Uruguay', 'Switzerland');
SELECT qv_q4('World Cup Stories', 'How many goals did Just Fontaine score at the 1958 World Cup?', 4, '9', '10', '11', '13');
SELECT qv_q4('World Cup Stories', 'What was the name of the dog that found the stolen World Cup trophy in 1966?', 2, 'Biscuit', 'Pickles', 'Rex', 'Willie');
SELECT qv_q4('World Cup Stories', 'Which team shocked Italy 1-0 in the 1966 group stage?', 3, 'Chile', 'South Korea', 'North Korea', 'Bulgaria');
SELECT qv_q4('World Cup Stories', 'Who scored the only goal when East Germany beat West Germany in 1974?', 1, 'Jürgen Sparwasser', 'Joachim Streich', 'Martin Hoffmann', 'Hans-Jürgen Kreische');
SELECT qv_q4('World Cup Stories', 'Which country was originally chosen to host the 1986 World Cup before withdrawing?', 4, 'Peru', 'Chile', 'United States', 'Colombia');
SELECT qv_q4('World Cup Stories', 'Who scored five goals in a single match at the 1994 World Cup?', 2, 'Hristo Stoichkov', 'Oleg Salenko', 'Romário', 'Jürgen Klinsmann');
SELECT qv_q4('World Cup Stories', 'How old was Roger Milla when he scored at the 1994 World Cup?', 3, '38', '40', '42', '44');
SELECT qv_q4('World Cup Stories', 'Who won the Golden Boot at the 1998 World Cup?', 1, 'Davor Šuker', 'Ronaldo', 'Gabriel Batistuta', 'Christian Vieri');
SELECT qv_q4('World Cup Stories', 'Which goalkeeper won the Golden Ball at the 2002 World Cup?', 4, 'Marcos', 'Iker Casillas', 'Rüştü Reçber', 'Oliver Kahn');
SELECT qv_q4('World Cup Stories', 'Who scored after about 11 seconds in the 2002 third-place match?', 2, 'İlhan Mansız', 'Hakan Şükür', 'Ahn Jung-hwan', 'Hasan Şaş');
SELECT qv_q4('World Cup Stories', 'Which referee sent off Zinedine Zidane in the 2006 final?', 3, 'Pierluigi Collina', 'Howard Webb', 'Horacio Elizondo', 'Markus Merk');
SELECT qv_q4('World Cup Stories', 'Which Uzbek referee took charge of the opening match of the 2010 World Cup?', 1, 'Ravshan Irmatov', 'Valentin Kovalenko', 'Ilgiz Tantashev', 'Vladislav Tseytlin');

-- ---------------------------------------------------------------- CLUB FOOTBALL
SELECT qv_q4('Club Football Legends', 'Which club won the 1961 European Cup, after Real Madrid had won the first five?', 3, 'AC Milan', 'Barcelona', 'Benfica', 'Inter Milan');
SELECT qv_q4('Club Football Legends', 'Who scored four goals for Real Madrid in the 1960 European Cup final?', 1, 'Ferenc Puskás', 'Alfredo Di Stéfano', 'Francisco Gento', 'Raymond Kopa');
SELECT qv_q4('Club Football Legends', 'Who won the first Ballon d''Or in 1956?', 4, 'Alfredo Di Stéfano', 'Raymond Kopa', 'Ferenc Puskás', 'Stanley Matthews');
SELECT qv_q4('Club Football Legends', 'Which goalkeeper won the 1963 Ballon d''Or?', 2, 'Gordon Banks', 'Lev Yashin', 'Dino Zoff', 'Sepp Maier');
SELECT qv_q4('Club Football Legends', 'Which club''s 1967 European Cup winners are known as the "Lisbon Lions"?', 3, 'Benfica', 'Sporting CP', 'Celtic', 'Rangers');
SELECT qv_q4('Club Football Legends', 'Which club''s team was lost in the 1949 Superga air disaster?', 1, 'Torino', 'Juventus', 'Genoa', 'Fiorentina');
SELECT qv_q4('Club Football Legends', 'Which Dynamo Kyiv forward won the 1975 Ballon d''Or?', 4, 'Igor Belanov', 'Andriy Shevchenko', 'Oleksandr Zavarov', 'Oleg Blokhin');
SELECT qv_q4('Club Football Legends', 'Which manager won the European Cup with Nottingham Forest in 1979 and 1980?', 2, 'Bob Paisley', 'Brian Clough', 'Ron Saunders', 'Don Revie');
SELECT qv_q4('Club Football Legends', 'Which Steaua goalkeeper saved four penalties in the 1986 European Cup final shoot-out?', 3, 'Bogdan Stelea', 'Silviu Lung', 'Helmuth Duckadam', 'Florin Prunea');
SELECT qv_q4('Club Football Legends', 'Which club won the 1991 European Cup on penalties against Marseille?', 1, 'Red Star Belgrade', 'Steaua București', 'Sampdoria', 'PSV Eindhoven');
SELECT qv_q4('Club Football Legends', 'Jean-Marc Bosman''s landmark court case began with a dispute with which club?', 4, 'Anderlecht', 'Club Brugge', 'Standard Liège', 'RFC Liège');
SELECT qv_q4('Club Football Legends', 'Which club did José Mourinho''s Porto beat in the 2004 Champions League final?', 2, 'Deportivo La Coruña', 'Monaco', 'Juventus', 'Chelsea');
SELECT qv_q4('Club Football Legends', 'Which team ended Arsenal''s 49-match unbeaten league run in 2004?', 3, 'Chelsea', 'Liverpool', 'Manchester United', 'Everton');
SELECT qv_q4('Club Football Legends', 'Whose penalty did Jerzy Dudek save to win the 2005 Champions League final?', 1, 'Andriy Shevchenko', 'Andrea Pirlo', 'Serginho', 'Kaká');
SELECT qv_q4('Club Football Legends', 'Which Uzbek club won the AFC Cup in 2011?', 4, 'Pakhtakor', 'Bunyodkor', 'Neftchi', 'Nasaf');

DROP FUNCTION qv_q4(VARCHAR, VARCHAR, INT, VARCHAR, VARCHAR, VARCHAR, VARCHAR);
