import {render} from '@testing-library/svelte'
import Badge from './Badge.svelte'

it('renders label with tone', () => {
  const {container} = render(Badge, {label: 'Paid', tone: 'success'})
  const badge = container.querySelector('.badge')!
  expect(badge.textContent!.trim()).to.eq('Paid')
  expect(badge.classList.contains('text-success-700')).to.be.true
})
