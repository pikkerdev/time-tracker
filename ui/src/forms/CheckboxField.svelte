<script lang="ts">
  import Icon from 'src/icons/Icon.svelte'

  export let label: string|undefined = undefined
  export let helpText = ''
  export let checked = false
  export let id = label ? label.replace(/\./g, '-') : ''
  export let group: any[] | undefined = undefined
  export let value: any = undefined
</script>

<div class="flex items-center gap-2 text-sm {$$props.class ?? ''}">
  <input {id} type="checkbox" {...$$restProps} bind:checked bind:group {value} class="disabled:opacity-50">
  {#if label}
    <label class="select-none text-stone-700" for={id}>{label}</label>
  {/if}
  {#if helpText}<span title={helpText} class="inline-flex text-stone-400"><Icon name="info-circle"/></span>{/if}
  <slot/>
</div>
