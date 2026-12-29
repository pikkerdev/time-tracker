import {render} from '@testing-library/svelte'
import Sidebar from './Sidebar.svelte'
import {t} from 'i18n'
import {user} from 'src/stores/auth'
import {debi} from 'src/stores/debi'
import type {DebiConnection, User} from 'src/api/types'

const connection = {url: 'https://debi.ee', companyId: '3g', enabled: true} as DebiConnection

describe('Sidebar', () => {
  beforeEach(() => user.set({firstName: 'A', lastName: 'B', name: 'A B', isAdmin: true} as User))
  afterEach(() => debi.set(undefined))

  function invoicesLink() {
    const {getAllByRole} = render(Sidebar)
    return getAllByRole('link').find(a => a.textContent!.includes(t.invoices.title)) as HTMLAnchorElement
  }

  it('links to own invoices without Debi', () => {
    debi.set({...connection, enabled: false})
    expect(invoicesLink().getAttribute('href')).to.equal('/invoices')
  })

  it('opens Debi when it is turned on', () => {
    debi.set(connection)
    const link = invoicesLink()
    expect(link.href).to.equal('https://debi.ee/sales-invoices?company=3g')
    expect(link.target).to.equal('_blank')
  })
})
