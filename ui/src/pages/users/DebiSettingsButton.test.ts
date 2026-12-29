import {fireEvent, render} from '@testing-library/svelte'
import {get} from 'svelte/store'
import DebiSettingsButton from './DebiSettingsButton.svelte'
import api from 'src/api/api'
import {t} from 'i18n'
import {debi} from 'src/stores/debi'
import type {DebiConnection} from 'src/api/types'

const connection: DebiConnection = {id: '1', url: 'https://debi.ee', companyId: '3g', companyName: 'Pikker', enabled: true}

describe('DebiSettingsButton', () => {
  afterEach(() => {
    vi.restoreAllMocks()
    debi.set(undefined)
  })

  async function open() {
    const {getByRole} = render(DebiSettingsButton)
    await fireEvent.click(getByRole('button', {name: t.debi.title}))
    await vi.waitFor(() => expect(document.querySelector('.modal')).to.exist)
    return document.querySelector('.modal')!
  }

  const button = (modal: Element, label: string) => Array.from(modal.querySelectorAll('button')).find(b => b.textContent!.trim() == label)!

  it('turns Debi on with an API key', async () => {
    vi.spyOn(api, 'get').mockResolvedValue({unlinkedInvoices: 0})
    const post = vi.spyOn(api, 'post').mockResolvedValue({connection, unlinkedInvoices: 2})
    const modal = await open()
    expect(modal.querySelector('a')!.href).to.equal('https://debi.ee/settings/api-keys')

    await fireEvent.input(modal.querySelector('input[type=password]')!, {target: {value: 'pbk_1'}})
    await fireEvent.submit(modal.querySelector('form')!)

    await vi.waitFor(() => expect(modal.textContent).to.contain('Pikker'))
    expect(post.mock.calls[0][0]).to.equal('debi')
    expect(get(debi)).to.deep.equal(connection)
    expect(modal.querySelector('a[href="/invoices"]')).to.exist
  })

  it('shows the sync error and turns off', async () => {
    vi.spyOn(api, 'get').mockResolvedValue({connection: {...connection, syncError: 'debi.errors.unavailable'}, unlinkedInvoices: 0})
    const post = vi.spyOn(api, 'post').mockResolvedValue({connection: {...connection, enabled: false}, unlinkedInvoices: 0})
    vi.spyOn(window, 'confirm').mockReturnValue(true)
    const modal = await open()
    expect(modal.textContent).to.contain(t.debi.errors.unavailable)

    await fireEvent.click(button(modal, t.debi.turnOff))

    expect(post).toHaveBeenCalledWith('debi/enabled', 'false')
    await vi.waitFor(() => expect(button(modal, t.debi.turnOn)).to.exist)
  })
})
