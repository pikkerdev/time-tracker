<script lang="ts">
  import {t} from 'i18n'
  import Icon from 'src/icons/Icon.svelte'

  export let label: string|undefined = undefined
  export let helpText = ''
  export let value: string|number = ''
  export let validator: ((value: string) => string)|undefined = undefined
  export let id = label?.replace(/\./g, '-')

  export let minlength = 0
  export let maxlength = 100
  export let required = true

  interface $$Events {input: FormEvent; change: FormEvent; focus: FormEvent; blur: FormEvent; paste: ClipboardEvent, keydown: KeyboardEvent}

  let input: HTMLInputElement
  $: if (input && validator) input.setCustomValidity(validator(value as string))
</script>

<div class="form-field {$$props.class ?? ''}">
  {#if label}
    <label for={id} class="field-label">
      {label}
      {#if !required}<span class="font-normal text-stone-400">· {t.general.optional}</span>{/if}
      {#if helpText}<span title={helpText} class="ml-0.5 inline-flex align-[-2px] text-stone-400"><Icon name="info-circle"/></span>{/if}
    </label>
  {/if}
  <slot {id}>
    <div class="relative flex">
      <input {id} bind:this={input} bind:value on:input on:change on:focus on:blur on:keydown on:paste {minlength} {maxlength} {required} aria-label={label ? undefined : $$restProps.title} {...$$restProps} class="input">
      <slot name="after"/>
    </div>
  </slot>
</div>

