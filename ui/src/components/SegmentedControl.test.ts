import {fireEvent, render} from '@testing-library/svelte'
import SegmentedControl from './SegmentedControl.svelte'

it('selects option on click', async () => {
  const {container} = render(SegmentedControl, {options: {hours: 'Hours', revenue: 'Revenue'}, value: 'hours'})
  const buttons = container.querySelectorAll('button')
  expect(buttons).to.have.length(2)
  expect(buttons[0].getAttribute('aria-checked')).to.eq('true')
  await fireEvent.click(buttons[1])
  expect(buttons[1].getAttribute('aria-checked')).to.eq('true')
  expect(buttons[0].getAttribute('aria-checked')).to.eq('false')
})
