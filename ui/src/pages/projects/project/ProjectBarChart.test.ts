import {render} from '@testing-library/svelte'
import ProjectBarChart from './ProjectBarChart.svelte'
import {toISODate} from 'i18n'

it('renders bars for months with data', () => {
  const month = toISODate(new Date(), d => d.setDate(1))
  const {container} = render(ProjectBarChart, {data: {[month]: {billedHours: 10, unbilledHours: 2.5, billedRevenue: 0, unbilledRevenue: 0, workValue: 0, unpaidRevenue: 0}}})
  expect(container.querySelectorAll('rect[rx]')).to.have.length(1)
  expect(container.textContent).to.contain('12.5')
})
