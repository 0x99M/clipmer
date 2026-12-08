// The demo profile the screenshots are taken from. Everything here is made up:
// example.com addresses, 555-01xx phone numbers, 192.0.2.x (the documentation
// range) and a key that says it is not real. Nothing is read from the machine.

function buildProfile(now = Date.now()) {
  const min = 60 * 1000;
  const hr = 60 * min;
  let n = 0;
  const entry = (content, ageMs, extra = {}) => ({
    id: `demo-${++n}`,
    type: 'text',
    content,
    preview: content.slice(0, 200),
    truncated: false,
    timestamp: now - ageMs,
    note: '',
    hidden: false,
    ...extra,
  });

  // Short entries first, so the default view shows about eight rows.
  const history = [
    entry('jordan.lee@example.com', 1 * min),
    entry('https://meet.example.com/wkly-sync-demo', 6 * min),
    entry('#E95420', 10 * min),
    entry('EXAMPLE_API_KEY=demo_9f2c_not_a_real_key_00000000', 14 * min, { hidden: true }),
    entry('Support line: (503) 555-0199', 20 * min),
    entry('const total = items.reduce((sum, item) => sum + item.price, 0);', 28 * min),
    entry(
      'Shipping address:\nJordan Lee\n742 Example Street, Apt 5\nSpringfield, OR 97477\n(503) 555-0142',
      35 * min,
      { note: 'home' }
    ),
    entry(
      'Hi there, thanks for getting in touch! You can reset your password from Settings → Account → Reset password. If the email doesn\'t arrive within a few minutes, reply here and I\'ll sort it out.',
      48 * min,
      { note: 'password reset' }
    ),
    entry('Billing address: 1600 Sample Avenue, Suite 200, Portland, OR 97201', 1 * hr + 5 * min),
    entry(
      'Thanks for your order! Refunds go back to the original payment method within 5–7 business days. Your order number is EX-48213.',
      2 * hr + 10 * min,
      { note: 'refund, EU customers' }
    ),
    entry('Staging server address: 192.0.2.10', 3 * hr),
    entry(
      'Happy to help! Our office hours are Monday to Friday, 9:00 to 17:00. Outside those hours, email support@example.com and we\'ll reply the next working day.',
      5 * hr
    ),
  ];

  const byId = (i) => history[i].id;
  const groups = [
    { id: 'demo-folder-replies', name: 'Replies', memberIds: [byId(7), byId(9), byId(11)], createdAt: now - 30 * 24 * hr },
    { id: 'demo-folder-addresses', name: 'Addresses', memberIds: [byId(6), byId(8)], createdAt: now - 20 * 24 * hr },
    { id: 'demo-folder-work', name: 'Work', memberIds: [byId(5), byId(10)], createdAt: now - 10 * 24 * hr },
  ];

  return {
    history,
    groups,
    // Pro is switched on here and nowhere else. The harness answers the
    // licence channels from this flag; no key is validated or stored.
    pro: true,
    licenseEmail: 'demo@example.com',
    settings: {
      // The app's own default (store defaults in linux/main.js), so the
      // screenshots match what a fresh install shows.
      theme: 'dark',
      accentColor: '#E95420',
      shortcut: 'Ctrl+Shift+D',
      autoPaste: false,
      autoScrollTop: true,
      autoClearSearch: true,
      closeSettingsOnOpen: true,
      autoFocusFirst: false,
      activeFilter: 'all',
      fontSize: 13,
      minimalView: false,
      rememberPosition: true,
      windowOpacity: 1,
      autostart: false,
    },
  };
}

module.exports = { buildProfile };
