import {render} from '@testing-library/svelte'
import Stat from './Stat.svelte'

describe('Stat', () => {
  it('renders label and value', () => {
    const {container} = render(Stat, {label: 'Total hours', value: '12.5', hint: 'last month'})
    const stat = container.querySelector('.stat')!
    expect(stat.tagName).to.eq('DIV')
    expect(stat.textContent).to.contain('Total hours')
    expect(stat.textContent).to.contain('12.5')
    expect(stat.textContent).to.contain('last month')
  })

  it('renders as button when clickable', () => {
    const {container} = render(Stat, {label: 'Unpaid', value: 1, onclick: () => {}})
    expect(container.querySelector('button.stat')).to.exist
  })
})
