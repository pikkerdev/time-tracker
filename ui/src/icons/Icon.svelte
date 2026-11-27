<script lang="ts">
  import icons from './icons'

  export let name: string
  export let strokeWidth = '1.75'
</script>

{@html icons[name]?.replace('<svg', `<svg class="icon shrink-0 ${name} ${$$props.class ?? ''}" stroke-width=${strokeWidth} focusable="false" aria-hidden="true"`) ?? 'NO-ICON-' + name}
