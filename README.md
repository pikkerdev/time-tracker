# Time Tracker

A simpler, less cluttered and more opinionated time management system - an alternative to [Kimai](https://www.kimai.org/) etc.

## Technical stack

Built with:
* [Database](db): PostgreSQL
* [Backend](src): Kotlin/Klite
* [Unit tests](test): JUnit
* [Frontend](ui): Svelte/TailwindCSS/TypeScript, including:
  * Internationalization
  * TypeScript types generation
  * Unit tests
* [Development config](.env)

Prerequisites (install these first):
* JDK 25+
* Node 24+
* Docker

## Deployment

Deployed with [Kloud](https://github.com/angryziber/kloud): GitHub Actions build the image, push it to ghcr.io and run Kloud's `deploy-app.sh` on the server via ssh.
Prod-specific config is in [compose.deploy.yml](compose.deploy.yml) and `.env.prod` in the `timetracker` directory on the server.

## Debi connection

An admin can turn on [Debi](https://debi.ee) on the Users page with an API key that can make changes (created in Debi under Settings > API keys).

While it is on, invoices are created as drafts in Debi, and the Invoices tab opens Debi. The status is synced back every 5 minutes. When an invoice is deleted or credited in Debi, its time entries can be invoiced again. Invoices made in TimeTracker earlier are linked by number and net amount.
