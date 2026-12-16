const paths: Record<string, React.ReactNode> = {
  pin: (<><path d="M20 10c0 5-8 10-8 10s-8-5-8-10a8 8 0 0 1 16 0Z"/><circle cx="12" cy="10" r="3"/></>),
  search: (<><circle cx="11" cy="11" r="7"/><path d="m21 21-4.3-4.3"/></>),
  filter: (<path d="M4 6h16M7 12h10M10 18h4"/>),
  area: (<><rect x="4" y="4" width="16" height="16" rx="2"/><path d="M4 9h5V4M20 15h-5v5"/></>),
  users: (<><circle cx="9" cy="8" r="3.5"/><path d="M3 20c0-3.3 2.7-5.5 6-5.5s6 2.2 6 5.5M16 5.2a3.5 3.5 0 0 1 0 6.1M18.5 14.9c1.7.8 2.5 2.4 2.5 5.1"/></>),
  home: (<><path d="m3 10 9-7 9 7v10H3z"/><path d="M9 20v-6h6v6"/></>),
  user: (<><circle cx="12" cy="8" r="4"/><path d="M4 21c0-4 3.6-6.5 8-6.5s8 2.5 8 6.5"/></>),
  plus: (<path d="M12 5v14M5 12h14"/>),
  shield: (<><path d="M12 3l7 3v5c0 4.5-3 8.5-7 10-4-1.5-7-5.5-7-10V6z"/><path d="m9 12 2 2 4-4"/></>),
  logout: (<><path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><path d="m16 17 5-5-5-5M21 12H9"/></>),
  arrow: (<path d="M4 12h15m-6-6 6 6-6 6"/>),
  back: (<path d="M20 12H5m6-6-6 6 6 6"/>),
  eye: (<><path d="M2 12s3.5-6.5 10-6.5S22 12 22 12s-3.5 6.5-10 6.5S2 12 2 12Z"/><circle cx="12" cy="12" r="3"/></>),
  info: (<><circle cx="12" cy="12" r="9"/><path d="M12 11v5M12 8h.01"/></>),
  check: (<path d="m4 12.5 5 5L20 6.5"/>),
  x: (<path d="M6 6l12 12M18 6 6 18"/>),
  upload: (<><path d="M12 16V4m0 0 4 4m-4-4L8 8"/><path d="M4 16v3a1 1 0 0 0 1 1h14a1 1 0 0 0 1-1v-3"/></>),
  building: (<><rect x="5" y="3" width="14" height="18" rx="1"/><path d="M9 7h2m2 0h2M9 11h2m2 0h2M9 15h2m2 0h2"/></>),
  chev: (<path d="m9 6 6 6-6 6"/>),
  heart: (<path d="M12 20.5C7 16.5 3.5 13.2 3.5 9.3A4.6 4.6 0 0 1 12 6a4.6 4.6 0 0 1 8.5 3.3c0 3.9-3.5 7.2-8.5 11.2Z"/>),
  bell: (<><path d="M6 9.5a6 6 0 0 1 12 0c0 4 1.2 5.5 2 6.5H4c.8-1 2-2.5 2-6.5Z"/><path d="M10 20a2.2 2.2 0 0 0 4 0"/></>),
  mail: (<><rect x="3" y="5" width="18" height="14" rx="2"/><path d="m3.5 7 8.5 6 8.5-6"/></>),
  receipt: (<><path d="M6 3h12v18l-2-1.5L14 21l-2-1.5L10 21l-2-1.5L6 21z"/><path d="M9 8h6M9 12h6M9 16h4"/></>),
  clock: (<><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3.5 2"/></>),
}
function Icon({ name, filled = false }: { name: string; filled?: boolean }) {
  return (
    <svg className={'icon' + (filled ? ' icon-filled' : '')}
      viewBox="0 0 24 24" aria-hidden="true">
      {paths[name]}
    </svg>
  )
}
export default Icon
