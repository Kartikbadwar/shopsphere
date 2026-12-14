import { STATUS_LABEL } from '../utils.js';

export default function StatusBadge({ status }) {
  return <span className={`status ${status}`}>{STATUS_LABEL[status] || status}</span>;
}
