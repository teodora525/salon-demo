import { Injectable } from '@angular/core';
import jsPDF from 'jspdf';
import autoTable from 'jspdf-autotable';
import { paymentMethodLabel } from '../shared/label-maps';

import {
  DailyRevenueDto,
  EmployeeReservationCountDto,
  ServiceRevenueDto,
  MonthlyRevenueDto,
  EmployeePerformanceDto,
  PaymentMethodStatsDto,
  KpiDto
} from '../models/reports.model';


const SR_MONTHS = [
  'januar','februar','mart','april','maj','jun',
  'jul','avgust','septembar','oktobar','novembar','decembar'
];

function asciiSr(input: string | null | undefined): string {
  if (!input) return '';
  return input
    .replace(/č/g, 'c').replace(/Č/g, 'C')
    .replace(/ć/g, 'c').replace(/Ć/g, 'C')
    .replace(/đ/g, 'dj').replace(/Đ/g, 'Dj')
    .replace(/š/g, 's').replace(/Š/g, 'S')
    .replace(/ž/g, 'z').replace(/Ž/g, 'Z');
}

@Injectable({ providedIn: 'root' })
export class ReportPdfService {
  generateAndPrint(opts: {
    salonName?: string;
    from: string;
    to: string;
    prevFrom?: string;
    prevTo?: string;
    kpi: KpiDto | null;
    prevKpi?: KpiDto | null;

    daily: DailyRevenueDto[];
    byEmployee: EmployeeReservationCountDto[];
    byService: ServiceRevenueDto[];
    monthly: MonthlyRevenueDto[];
    performance: EmployeePerformanceDto[];
    payments: PaymentMethodStatsDto[];

    money: (n: number) => string;
    monthLabel: (y: number, m: number) => string;
    pctLabel?: (p: number) => string;
    delta?: {
      revenuePct: number; invoicesPct: number; avgPct: number; cashPct: number; cardPct: number;
    };
  }) {
    const doc = new jsPDF({ unit: 'pt', format: 'a4' });

    const W = doc.internal.pageSize.getWidth();
    const margin = 40;

    const title = asciiSr(opts.salonName ? `${opts.salonName} - Izvestaji` : 'Izvestaji');
    doc.setFont('helvetica', 'bold');
    doc.setFontSize(18);
    doc.text(title, margin, 50);

    doc.setFont('helvetica', 'normal');
    doc.setFontSize(11);
    doc.text(`Period: ${opts.from} - ${opts.to}`, margin, 72);

    if (opts.prevFrom && opts.prevTo) {
      doc.text(`Prethodni period: ${opts.prevFrom} - ${opts.prevTo}`, margin, 88);
    }

    // KPI blok
    let y = 110;
    if (opts.kpi) {
      doc.setFont('helvetica', 'bold');
      doc.setFontSize(12);
      doc.text('TOP', margin, y);
      y += 12;

      const k = opts.kpi;
      const rows: any[] = [
        ['Ukupan prihod', opts.money(k.totalRevenue)],
        ['Broj racuna', String(k.invoiceCount)],
        ['Prosek racuna', opts.money(k.avgInvoice)],
        ['Top usluga', `${asciiSr(k.topServiceName)} (${opts.money(k.topServiceRevenue)})`],
        ['Top zaposleni', `${asciiSr(k.topEmployeeName)} (${opts.money(k.topEmployeeRevenue)})`],
        ['Gotovina', `${opts.money(k.cashRevenue)} (${k.cashCount})`],
        ['Kartica', `${opts.money(k.cardRevenue)} (${k.cardCount})`],
      ];

      autoTable(doc, {
        startY: y,
        theme: 'grid',
        head: [['', 'Vrednost']],
        body: rows,
        styles: { fontSize: 10, cellPadding: 6 },
        headStyles: { fontStyle: 'bold' },
        columnStyles: { 0: { cellWidth: 180 }, 1: { cellWidth: W - margin * 2 - 180 } },
        margin: { left: margin, right: margin }
      });

      y = (doc as any).lastAutoTable.finalY + 18;
    }

    // Poređenje perioda (ako ima)
    if (opts.kpi && opts.prevKpi && opts.delta) {
      doc.setFont('helvetica', 'bold');
      doc.setFontSize(12);
      doc.text('Poredjenje sa prethodnim periodom', margin, y);
      y += 10;

      const d = opts.delta;
      const pct = opts.pctLabel ?? ((p: number) => `${p > 0 ? '+' : ''}${p.toFixed(1)}%`);
      const rows: any[] = [
        ['Prihod', opts.money(opts.kpi.totalRevenue), opts.money(opts.prevKpi.totalRevenue), pct(d.revenuePct)],
        ['Broj racuna', String(opts.kpi.invoiceCount), String(opts.prevKpi.invoiceCount), pct(d.invoicesPct)],
        ['Prosecan racun', opts.money(opts.kpi.avgInvoice), opts.money(opts.prevKpi.avgInvoice), pct(d.avgPct)],
        ['Gotovina', opts.money(opts.kpi.cashRevenue), opts.money(opts.prevKpi.cashRevenue), pct(d.cashPct)],
        ['Kartica', opts.money(opts.kpi.cardRevenue), opts.money(opts.prevKpi.cardRevenue), pct(d.cardPct)],
      ];

      autoTable(doc, {
        startY: y + 6,
        theme: 'grid',
        head: [['Stavka', 'Trenutno', 'Prethodno', 'Promena']],
        body: rows,
        styles: { fontSize: 10, cellPadding: 6 },
        headStyles: { fontStyle: 'bold' },
        margin: { left: margin, right: margin }
      });

      y = (doc as any).lastAutoTable.finalY + 18;
    }

    // Helper za sekcije
    const addSection = (titleTxt: string, head: string[], body: any[]) => {
      // nova strana ako nema mesta
      const bottom = doc.internal.pageSize.getHeight() - 60;
      if (y > bottom) {
        doc.addPage();
        y = 50;
      }
      doc.setFont('helvetica', 'bold');
      doc.setFontSize(12);
      doc.text(titleTxt, margin, y);
      y += 8;

      autoTable(doc, {
        startY: y + 6,
        theme: 'striped',
        head: [head],
        body,
        styles: { fontSize: 10, cellPadding: 6 },
        headStyles: { fontStyle: 'bold' },
        margin: { left: margin, right: margin }
      });

      y = (doc as any).lastAutoTable.finalY + 16;
    };

    // Tabele (detalji)
    addSection('Promet po danu', ['Datum', 'Ukupno'], opts.daily.map(x => [x.date, opts.money(x.total)]));
    addSection('Rezervacije po zaposlenom', ['Zaposleni', 'Broj'], opts.byEmployee.map(x => [asciiSr(x.employeeName), String(x.count)]));
    addSection('Prihod po usluzi', ['Usluga', 'Ukupno'], opts.byService.map(x => [asciiSr(x.serviceName), opts.money(x.totalRevenue)]));
    addSection('Mesecni promet', ['Mesec', 'Ukupno'],
      opts.monthly.map(x => {
        const yy = Number((x as any).year);
        const mm = Number((x as any).month);
        const label = `${SR_MONTHS[(mm || 1) - 1]} ${yy}.`;
        return [label, opts.money((x as any).total)];
      })
    );
    addSection('Ucinak zaposlenih', ['Zaposleni', 'Usluga', 'Ukupno'], opts.performance.map(x => [asciiSr(x.employeeName), String(x.serviceCount), opts.money(x.revenue)]));
    addSection('Nacini placanja', ['Metod', 'Broj', 'Ukupno'], opts.payments.map(x => [asciiSr(paymentMethodLabel(x.method)), String(x.count), opts.money(x.total)]));

    // Footer
    const printedAt = asciiSr(new Date().toLocaleString('sr-RS'));
    doc.setFont('helvetica', 'normal');
    doc.setFontSize(9);
    doc.text(`Generisano: ${printedAt}`, margin, doc.internal.pageSize.getHeight() - 30);

    // Open + Print
    const blob = doc.output('blob');
    const url = URL.createObjectURL(blob);

    const w = window.open(url, '_blank');
    if (!w) {
      // ako popup blokira, fallback: download
      doc.save(`izvestaji_${opts.from}_do_${opts.to}.pdf`);
      URL.revokeObjectURL(url);
      return;
    }

    // čekamo da se PDF učita pa štampamo
    w.addEventListener('load', () => {
      w.focus();
      w.print();
    });
    setTimeout(() => URL.revokeObjectURL(url), 60_000);
  }
}
