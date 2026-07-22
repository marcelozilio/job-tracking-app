# Documentação de implementação do backend

Cópia dos documentos usados para planejar e distribuir o desenvolvimento do
backend em tarefas. Os originais permanecem em `../../docs/` (fonte de
verdade); esta pasta existe para a equipe de desenvolvimento não precisar
navegar até a raiz do monorepo para achar o que precisa implementar.

| Arquivo | Conteúdo |
|---|---|
| `jira-backend-stories.txt` | Épico, história e 8 subtarefas (TRACK-003 a TRACK-010) prontas para importar/adaptar num board Jira. Cada subtarefa descreve classes, métodos, queries SQL e critérios de aceite no nível de detalhe necessário para reconstruir o backend do zero. Verificado por engenharia reversa contra o código-fonte em 2026-07-22 (ver nota no fim do arquivo). |
| `07-implementation-plan.md` | Plano de implementação em fases, visão de alto nível (complementa o detalhamento do jira-backend-stories.txt). |
| `09-backend.md` | Arquitetura do backend: camadas, packages, datasources, segurança, logs. |

Se algum desses documentos for atualizado, atualize também a cópia em
`../../docs/` (ou vice-versa) para não divergirem.
