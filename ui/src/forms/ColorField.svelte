<script lang="ts">
  import FormField from './FormField.svelte'

  export let label: string | undefined = undefined
  export let value: string = '#4a90e2'
  export let id: string | undefined = undefined
</script>

<FormField bind:id {label} let:id>
  <div class="flex gap-2">
    <input type="color" bind:value aria-label={label} class="h-9 w-11 shrink-0 cursor-pointer rounded-md border border-stone-300 bg-white p-1 shadow-xs"/>
    <input {id} type="text" bind:value maxlength="7" pattern="#[0-9a-fA-F]{'{6}'}" class="font-mono uppercase"/>
  </div>
</FormField>

<style>
  input[type="color"]::-webkit-color-swatch-wrapper {
    padding: 0;
  }

  input[type="color"]::-webkit-color-swatch {
    border: none;
    border-radius: 4px;
  }

  input[type="color"]::-moz-color-swatch {
    border: none;
    border-radius: 4px;
  }
</style>
