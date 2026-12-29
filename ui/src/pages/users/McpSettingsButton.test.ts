import {fireEvent, render} from '@testing-library/svelte'
import McpSettingsButton from './McpSettingsButton.svelte'
import api from 'src/api/api'
import {t} from 'i18n'
import type {ApiKey} from 'src/api/types'

const key: ApiKey = {id: '1', key: 'tt-123', name: 'MCP', createdAt: '2026-01-01T00:00:00Z'}

describe('McpSettingsButton', () => {
  afterEach(() => vi.restoreAllMocks())

  async function openAndGetValues() {
    const {getByText} = render(McpSettingsButton)
    await fireEvent.click(getByText(t.mcp.title))
    await vi.waitFor(() => expect(document.querySelectorAll('.modal input')).to.have.length(2))
    return Array.from(document.querySelectorAll<HTMLInputElement>('.modal input')).map(i => i.value)
  }

  it('shows the existing token', async () => {
    vi.spyOn(api, 'get').mockResolvedValue([key])
    const post = vi.spyOn(api, 'post')
    expect(await openAndGetValues()).to.deep.equal([`${location.origin}/mcp`, 'Authorization: Bearer tt-123'])
    expect(post).not.toHaveBeenCalled()
  })

  it('creates a token when there is none', async () => {
    vi.spyOn(api, 'get').mockResolvedValue([])
    vi.spyOn(api, 'post').mockResolvedValue(key)
    expect((await openAndGetValues())[1]).to.contain('tt-123')
  })
})
