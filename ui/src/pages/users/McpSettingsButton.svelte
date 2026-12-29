<script lang="ts">
  import {t} from 'i18n'
  import api from 'src/api/api'
  import type {ApiKey} from 'src/api/types'
  import Button from 'src/components/Button.svelte'
  import Modal from 'src/components/Modal.svelte'
  import FormField from 'src/forms/FormField.svelte'
  import {showToast} from 'src/stores/toasts'

  let show = false
  let key: ApiKey|undefined

  $: fields = key ? [
    [t.mcp.url, `${location.origin}/mcp`],
    [t.mcp.header, `Authorization: Bearer ${key.key}`]
  ] : []

  async function open() {
    key ??= (await api.get<ApiKey[]>('api-keys'))[0] ?? await api.post<ApiKey>('api-keys')
    show = true
  }

  async function copy(value: string) {
    await navigator.clipboard.writeText(value)
    showToast(t.general.copied)
  }
</script>

<Button icon="lock" label={t.mcp.title} onclick={open}/>

<Modal title={t.mcp.title} bind:show>
  <p class="mb-3 text-sm text-stone-600">{t.mcp.description}</p>
  <p class="mb-4 text-sm text-stone-500">{t.mcp.shared}</p>
  {#each fields as [label, value]}
    <FormField {label} {value} readonly class="mb-4">
      <Button slot="after" class="default ml-2" label={t.general.copy} onclick={() => copy(value)}/>
    </FormField>
  {/each}
</Modal>
