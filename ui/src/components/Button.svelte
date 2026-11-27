<script lang="ts">
  import Icon from 'src/icons/Icon.svelte'

  export let icon = ''
  export let size: 'sm'|''|'lg' = ''
  export let label = ''
  export let type: 'button'|'submit' = 'button'
  export let iconClass: string = ''
  export let onclick: (e: MouseEvent) => void = () => {}

  $: hasLabel = label || $$slots.default
</script>

<button {type} {onclick} aria-label={!hasLabel ? $$restProps.title : undefined} {...$$restProps} class="btn {$$props.class ?? 'default'} {size}" class:icon-only={icon && !hasLabel}>
  {#if icon}
    <Icon name={icon} class={iconClass}/>
  {/if}
  {#if hasLabel}
    <slot>{label}</slot>
  {/if}
</button>
