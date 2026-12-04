import { ServiceCardGrid } from "../components/catalog/ServiceCardGrid";
import { ServicePolicies } from "../components/policies/ServicePolicies";
import { ServicesHeader } from "../components/ServicesHeader";

export function ServicesPage() {
  return (
    <div className="page">
      <ServicesHeader />
      <ServiceCardGrid />
      <ServicePolicies />
    </div>
  );
}
