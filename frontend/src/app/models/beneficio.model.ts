export interface Beneficio {
  id: number;
  nome: string;
  descricao?: string;
  valor: number;
  ativo: boolean;
  version: number;
  createdAt?: string;
  updatedAt?: string;
}

export interface CreateBeneficioRequest {
  nome: string;
  descricao?: string;
  valor: number;
  ativo?: boolean;
}

export interface UpdateBeneficioRequest {
  nome: string;
  descricao?: string;
  valor: number;
  ativo?: boolean;
}

export interface TransferRequest {
  fromId: number;
  toId: number;
  amount: number;
}

export interface ApiError {
  error: string;
  message: string;
  status: number;
}
