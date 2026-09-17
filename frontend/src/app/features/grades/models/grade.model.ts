export interface Grade {
  id: number;
  code: string;
  name: string;
  pricePerLiter: number;
  tankId: number;
  tankCode: string;
}

export interface GradeRequest {
  code: string;
  name: string;
  pricePerLiter: number;
  tankId: number;
}
