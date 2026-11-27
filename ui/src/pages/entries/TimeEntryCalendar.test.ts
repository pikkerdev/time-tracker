import {fireEvent, render} from '@testing-library/svelte'
import TimeEntryCalendar from './TimeEntryCalendar.svelte'
import type {LocalDate} from 'src/api/types'

it('shows hours per day and selects a day', async () => {
  Element.prototype.scrollTo = () => {}
  const dates: LocalDate[] = ['2026-11-02', '2026-11-03']
  const {container} = render(TimeEntryCalendar, {dates, date: '2026-11-03', timeEntryHours: {'2026-11-02': {'#ff0000': 3, '#00ff00': 1.5}}})
  const days = container.querySelectorAll('button.day')
  expect(days).to.have.length(2)
  expect(days[0].textContent).to.contain('4.5')
  expect(days[1].getAttribute('aria-pressed')).to.eq('true')
  await fireEvent.click(days[0])
  expect(days[0].getAttribute('aria-pressed')).to.eq('true')
})
