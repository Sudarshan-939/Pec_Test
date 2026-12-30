CREATE TABLE IF NOT EXISTS users (id TEXT PRIMARY KEY,name TEXT,role TEXT,dept TEXT,cohort TEXT,salt TEXT,hash TEXT);
CREATE TABLE IF NOT EXISTS sessions (token TEXT PRIMARY KEY,user_id TEXT,expires INTEGER);
CREATE TABLE IF NOT EXISTS questions (id TEXT PRIMARY KEY,section TEXT,data TEXT,active INTEGER NOT NULL DEFAULT 1);
CREATE TABLE IF NOT EXISTS exams(id TEXT PRIMARY KEY,title TEXT,section TEXT,dept TEXT,cohort TEXT,owner TEXT,start INTEGER,finish INTEGER,ids TEXT,camera_enabled INTEGER NOT NULL DEFAULT 0);
CREATE TABLE IF NOT EXISTS attempts(exam TEXT,user_id TEXT,answers TEXT,started INTEGER,submitted INTEGER,score INTEGER,PRIMARY KEY(exam,user_id));
CREATE TABLE IF NOT EXISTS practice(user_id TEXT,question TEXT,correct INTEGER,PRIMARY KEY(user_id,question));