<script lang="ts">
  import {replaceValues, resolve, t} from 'i18n'
  import {Link} from '@keksworks/svelte-tiny-router'
  import api from 'src/api/api'
  import type {DebiSettings} from 'src/api/types'
  import Button from 'src/components/Button.svelte'
  import Modal from 'src/components/Modal.svelte'
  import Form from 'src/forms/Form.svelte'
  import FormField from 'src/forms/FormField.svelte'
  import {debi, loadDebi, updateDebi} from 'src/stores/debi'
  import {showToast} from 'src/stores/toasts'

  let show = false
  let settings: DebiSettings | undefined
  let changeKey = false
  let form = {url: 'https://debi.ee', apiKey: ''}

  $: connection = settings?.connection
  $: keysUrl = `${form.url.trim().replace(/\/+$/, '')}/settings/api-keys`

  async function open() {
    settings = await loadDebi()
    changeKey = false
    form = {url: settings.connection?.url ?? form.url, apiKey: ''}
    show = true
  }

  async function connect() {
    settings = updateDebi(await api.post<DebiSettings>('debi', form))
    form.apiKey = ''
    changeKey = false
    showToast(t.debi.connected)
  }

  async function setEnabled(enabled: boolean) {
    if (!enabled && !confirm(t.debi.turnOffConfirm)) return
    settings = updateDebi(await api.post<DebiSettings>('debi/enabled', enabled ? 'true' : 'false'))
    showToast(t.general.saved)
  }

  async function sync() {
    settings = updateDebi(await api.post<DebiSettings>('debi/sync'))
    if (!settings.connection?.syncError) showToast(t.debi.synced)
  }
</script>

<Button icon="credit-card" label={$debi?.enabled ? t.debi.titleOn : t.debi.title} onclick={open}/>

<Modal title={t.debi.title} bind:show>
  <p class="mb-4 text-sm text-stone-600">{t.debi.description}</p>
  {#if connection && !changeKey}
    <dl class="mb-4 divide-y divide-stone-100 rounded-lg border border-stone-200 text-sm">
      {#each [
        [t.debi.company, connection.companyName],
        [t.general.status, connection.enabled ? t.debi.on : t.debi.off],
        [t.debi.syncedAt, connection.syncedAt ? new Date(connection.syncedAt).toLocaleString() : '–']
      ] as [label, value]}
        <div class="flex justify-between gap-4 px-4 py-2.5">
          <dt class="text-stone-500">{label}</dt>
          <dd class="font-medium text-ink">{value}</dd>
        </div>
      {/each}
    </dl>
    {#if connection.enabled && connection.syncError}
      <p class="mb-4 text-sm text-danger-600">{t.debi.syncFailed}: {resolve(connection.syncError) ?? connection.syncError}</p>
    {/if}
    {#if connection.enabled && settings?.unlinkedInvoices}
      <p class="mb-4 text-sm text-stone-500">
        {replaceValues(t.debi.unlinked, {count: settings.unlinkedInvoices})}
        <Link to="/invoices" class="text-ink underline underline-offset-4">{t.debi.showUnlinked}</Link>
      </p>
    {/if}
    <div class="form-actions flex-wrap">
      <Button class="ghost" label={t.debi.changeKey} onclick={() => changeKey = true}/>
      {#if connection.enabled}
        <Button label={t.debi.turnOff} onclick={() => setEnabled(false)}/>
        <Button class="primary" icon="rotate-ccw" label={t.debi.sync} onclick={sync}/>
      {:else}
        <Button class="primary" label={t.debi.turnOn} onclick={() => setEnabled(true)}/>
      {/if}
    </div>
  {:else}
    <Form submit={connect} class="flex flex-col gap-4">
      <FormField label={t.debi.url} type="url" bind:value={form.url}/>
      <FormField label={t.debi.apiKey} type="password" autocomplete="off" placeholder="pbk_…" bind:value={form.apiKey} autofocus/>
      <p class="text-sm text-stone-500">
        {t.debi.apiKeyHelp}
        <a href={keysUrl} target="_blank" class="text-ink underline underline-offset-4">{t.debi.openApiKeys}</a>
      </p>
      <div class="form-actions">
        <Button class="primary" type="submit" label={t.debi.turnOn}/>
      </div>
    </Form>
  {/if}
</Modal>
