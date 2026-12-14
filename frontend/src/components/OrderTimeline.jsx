const STEPS = ['Order placed', 'Payment confirmed', 'Shipped', 'Delivered'];
const REACHED = { PENDING_PAYMENT: 0, CONFIRMED: 1, SHIPPED: 2, DELIVERED: 3 };

export default function OrderTimeline({ status }) {
  if (status === 'CANCELLED') {
    return <div className="timeline-cancelled">✕ This order was cancelled and the items were returned to stock.</div>;
  }
  const reached = REACHED[status] ?? 0;
  return (
    <ol className="timeline">
      {STEPS.map((label, i) => (
        <li key={label} className={i <= reached ? 'done' : ''}>
          <span className="dot">{i <= reached ? '✓' : i + 1}</span>
          <span className="label">{label}</span>
        </li>
      ))}
    </ol>
  );
}
