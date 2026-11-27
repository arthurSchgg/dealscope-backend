# Checklist de homologação do MVP

## Implementado no código
- Catálogo, ofertas, pesquisa local e descoberta externa com confirmação manual.
- Monitoramentos, favoritos, histórico gráfico/tabular, dashboard e notificações.
- Login de proprietário, sessões, CSRF, limitação de tentativas e autenticação Bearer.
- Conectores SerpApi e Mercado Livre, feeds HTTPS, quotas e atualização manual/agendada.
- PostgreSQL, Flyway, Docker Compose, documentação e testes.

## Gate de release
- [ ] Build Maven com Java 21 e todos os testes verdes.
- [ ] PostgreSQL inicializa e todas as migrações são aplicadas.
- [ ] Smoke test local e login/logout pelo navegador.
- [ ] Fluxo de busca, confirmação, favorito e monitoramento verificado com dados de teste.
- [ ] Verificar API de cada fornecedor com credenciais autorizadas (sem exceder limites).
- [ ] Confirmar tratamento de variantes, preços, frete, estoque desconhecido e falhas.
- [ ] SMTP testado com destinatário autorizado, se habilitado.
- [ ] Revisar segurança e exposição de rede; HTTPS e backups antes de deploy.
- [ ] Revisão e merge para develop após validação; release para main somente após homologação.

## Limitações
O código foi revisado estaticamente. Sintaxe do JavaScript verificada; build Maven, testes Java, navegador com backend real e migrações não foram executados. Ambiente de trabalho sem Maven/Docker e sem DNS para o repositório Maven. Nenhuma credencial externa, execução de cobrança ou deploy foi configurado. A cobertura de lojas e a correspondência de variantes dependem dos fornecedores. Token Mercado Livre renovado externamente. A pesquisa por especificações externas depende dos termos e da confirmação manual; não existe garantia de resultado exato universal. Filtros textuais do catálogo ainda usam processamento em memória. Não é versão homologada para produção.
