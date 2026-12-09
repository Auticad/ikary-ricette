import type { Customer } from "../api/pantry";

interface CustomerSelectProps {
  customers: Customer[];
  value: number;
  onChange: (customerId: number) => void;
}

/** Menu a tendina dei clienti (#customer_select di fetch-ikary). */
export function CustomerSelect({ customers, value, onChange }: CustomerSelectProps) {
  return (
    <p>
      <label htmlFor="customer_select">
        <strong>Cliente</strong>
      </label>
      <select
        id="customer_select"
        className="customer-select"
        value={value}
        onChange={(e) => onChange(Number(e.target.value))}
      >
        {customers.map((customer) => (
          <option key={customer.id} value={customer.id}>
            {customer.firstName} {customer.lastName}
          </option>
        ))}
      </select>
    </p>
  );
}
