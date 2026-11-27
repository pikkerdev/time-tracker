<script lang="ts">
  import type {FormEventHandler} from 'svelte/elements'

  export let submit: FormEventHandler<HTMLFormElement>

  export let validated = false
</script>

<form on:invalid|capture={() => validated = true} class:validated
      on:submit|preventDefault={submit} class={$$props.class ?? 'spaced'} {...$$restProps}>
  <slot/>
</form>
