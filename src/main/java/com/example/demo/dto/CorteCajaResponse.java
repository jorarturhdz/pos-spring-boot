package com.example.demo.dto;

import java.math.BigDecimal;

public record CorteCajaResponse( 
		 long totalVentas,
		    BigDecimal ingresoTotal,
		    BigDecimal totalEfectivo,
		    BigDecimal totalTarjeta,
		    BigDecimal totalTransferencia,
		    BigDecimal totalEntradasEfectivo,
		    BigDecimal totalRetirosEfectivo,
		    BigDecimal efectivoEnCaja,
		    BigDecimal gananciaNeta) {
}
