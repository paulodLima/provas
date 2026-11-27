INSERT INTO provas_db.disciplina (nome)
SELECT catalogo.nome
FROM (VALUES ('Língua Portuguesa'), ('Matemática'), ('Ciências'), ('Física'),
             ('Química'), ('Biologia'), ('História'), ('Geografia'), ('Filosofia'),
             ('Sociologia'), ('Inglês'), ('Espanhol'), ('Educação Física'), ('Artes'),
             ('Tecnologia'), ('Ensino Religioso')) AS catalogo(nome)
WHERE NOT EXISTS (
    SELECT 1 FROM provas_db.disciplina d WHERE d.nome = catalogo.nome
);

INSERT INTO provas_db.serie (nome)
SELECT catalogo.nome
FROM (VALUES ('4º Ano - Fundamental'), ('5º Ano - Fundamental'), ('6º Ano - Fundamental'),
             ('7º Ano - Fundamental'), ('8º Ano - Fundamental'), ('9º Ano - Fundamental'),
             ('1ª série - Ensino Médio'), ('2ª série - Ensino Médio'), ('3ª série - Ensino Médio')) AS catalogo(nome)
WHERE NOT EXISTS (
    SELECT 1 FROM provas_db.serie s WHERE s.nome = catalogo.nome
);
