<script lang="ts">
  import {t} from 'i18n'
  import FormField from 'src/forms/FormField.svelte'

  export let label: string|undefined = undefined
  export let value: string = ''
  export let maxlength = 1000
  export let rows = (value?.split('\n').length ?? 0) + 1
  export let inBytes = false
  export let required = true

  interface $$Events {input: FormEvent; change: FormEvent}

  const encoder = new TextEncoder()

  let textarea: HTMLTextAreaElement
  $: length = (inBytes ? encoder.encode(value ?? '').length : value?.length) ?? 0
  $: tooLong = length > maxlength
  $: textarea?.setCustomValidity(tooLong ? t.errors.tooLong : '')

  $: {
    const lines = value?.split('\n').length ?? 0
    if (lines > rows) rows = lines
  }
</script>

<FormField {label} {required} let:id>
  <textarea {id} bind:this={textarea} bind:value on:input on:change {rows} {required} {...$$restProps} class="py-2"></textarea>
  {#if length > maxlength * 0.8}
    <div class="mt-1 text-right text-xs tabular-nums" class:text-danger-600={tooLong} class:text-stone-400={!tooLong}>
      <span title={inBytes ? 'bytes' : undefined}>{length} / {maxlength}</span>
    </div>
  {/if}
</FormField>
