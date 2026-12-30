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

While it is on, TimeTracker sends only the selected times and the customer to Debi, which drafts and numbers the invoice, and the Invoices tab opens Debi. For a fixed price, the hours are sent without a price, and the net total set in Debi is read back. Late fees, other rows and payments are handled in Debi, TimeTracker only shows whether the invoice is sent or paid. The project page shows (without VAT) the work done, what is billed (invoices minus credits), unpaid and not billed yet.

Invoices are checked every 5 minutes by the `externalId` given by TimeTracker:

* one that Debi has not received is sent again; one that Debi refused can be sent again or cancelled on the Time entries page
* when an invoice is deleted in Debi, its times can be invoiced again
* when it is fully credited and not reissued, the Time entries page asks once whether to bill the times again

Invoices made in TimeTracker earlier are linked by number and net amount.
