INSERT INTO setores (nome, sigla) VALUES
    ('Coordenação de Tecnologia da Informação', 'COTIC'),
    ('Manutenção', 'MAN');

INSERT INTO categorias (nome, descricao, setor_id) VALUES
    ('Problemas com computadores', 'Defeitos em computadores, notebooks e periféricos.', 1),
    ('Problemas com internet', 'Indisponibilidade ou instabilidade de rede e Wi-Fi.', 1),
    ('Problemas com projetores', 'Falhas em projetores e equipamentos de apresentação.', 2),
    ('Problemas de infraestrutura', 'Demandas de manutenção predial e infraestrutura física.', 2);

INSERT INTO usuarios (nome, email, matricula, tipo, setor_id) VALUES
    ('Ana Solicitante', 'ana.solicitante@ifrn.edu.br', '202400001', 'SOLICITANTE', NULL),
    ('Bruno Solicitante', 'bruno.solicitante@ifrn.edu.br', '202400002', 'SOLICITANTE', NULL),
    ('Carla Técnica COTIC', 'carla.tecnica@ifrn.edu.br', '202300101', 'TECNICO', 1),
    ('Diego Técnico Manutenção', 'diego.tecnico@ifrn.edu.br', '202300102', 'TECNICO', 2);
