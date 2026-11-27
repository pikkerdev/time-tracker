<script lang="ts">
  import {t} from 'i18n'
</script>

<span class="flex items-center gap-2.5 {$$props.class ?? ''}">
  <span class="flex size-7 items-center justify-center rounded-md bg-ink">
    <img src="/favicon.svg" class="h-4" alt="">
  </span>
  <span class="text-[15px] font-semibold tracking-tight text-ink">{t.title}</span>
</span>
