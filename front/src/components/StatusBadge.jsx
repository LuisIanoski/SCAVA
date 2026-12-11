import { CheckCircle2, XCircle } from 'lucide-react';

export function AccessStatusBadge({ status }) {
  const isLiberado = String(status).toUpperCase() === 'LIBERADO';

  if (isLiberado) {
    return (
      <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-semibold tracking-wide bg-[#16A34A]/15 text-[#16A34A] border border-[#16A34A]/30">
        <CheckCircle2 className="w-3.5 h-3.5" />
        LIBERADO
      </span>
    );
  }

  return (
    <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-semibold tracking-wide bg-[#DC2626]/15 text-[#DC2626] border border-[#DC2626]/30">
      <XCircle className="w-3.5 h-3.5" />
      NEGADO
    </span>
  );
}

export function VehicleAuthBadge({ authorized }) {
  if (authorized) {
    return (
      <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-semibold bg-[#16A34A]/15 text-[#16A34A] border border-[#16A34A]/30">
        <span className="w-1.5 h-1.5 rounded-full bg-[#16A34A]" />
        Ativo
      </span>
    );
  }

  return (
    <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-semibold bg-[#DC2626]/15 text-[#DC2626] border border-[#DC2626]/30">
      <span className="w-1.5 h-1.5 rounded-full bg-[#DC2626]" />
      Bloqueado
    </span>
  );
}
