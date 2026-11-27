<script lang="ts">
  export let tone: 'neutral'|'info'|'success'|'warning'|'danger' = 'neutral'
  export let label = ''

  const tones = {
    neutral: 'bg-stone-100 text-stone-600 ring-stone-200',
    info: 'bg-info-50 text-info-700 ring-info-200',
    success: 'bg-success-50 text-success-700 ring-success-200',
    warning: 'bg-warning-50 text-warning-700 ring-warning-200',
    danger: 'bg-danger-50 text-danger-700 ring-danger-200'
  }
</script>

<span class="badge inline-flex items-center rounded-md px-1.5 py-0.5 text-xs font-medium whitespace-nowrap ring-1 ring-inset {tones[tone]} {$$props.class ?? ''}">
  <slot>{label}</slot>
</span>
