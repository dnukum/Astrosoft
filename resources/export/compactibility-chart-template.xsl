<?xml version='1.0'?>
<xsl:stylesheet version="1.1" xmlns:xsl="http://www.w3.org/1999/XSL/Transform" 
xmlns:fo="http://www.w3.org/1999/XSL/Format" exclude-result-prefixes="fo">	


	<xsl:template name="compactibility-chart-template">
		
		<fo:table width="490pt" margin-top="40pt" table-layout="fixed" keep-with-next.within-page="always">
			<fo:table-column column-width="490pt"/>
			<fo:table-body> <fo:table-row> <fo:table-cell padding-top="5pt" padding-after="5pt" >
				<fo:block text-align="center">
					 Boy Horoscope
				</fo:block>
			</fo:table-cell></fo:table-row></fo:table-body>
		</fo:table>
		
		<fo:table width="490pt" margin-top="10pt" table-layout="fixed">
			<fo:table-column column-width="245pt"/>
			<fo:table-column column-width="245pt"/>
			<fo:table-body> <fo:table-row> 
				<fo:table-cell padding-top="5pt" padding-after="5pt"  >
					<fo:block margin-top="20pt" >
						
						<xsl:apply-templates select="Boy/Chart[@Name='Rasi']" /> 

					</fo:block>
				</fo:table-cell>
			
				<fo:table-cell padding-top="5pt" padding-after="5pt"  >
					<fo:block margin-top="20pt" >
						
						<xsl:apply-templates select="Boy/Chart[@Name='Navamsa']" /> 

					</fo:block>
			</fo:table-cell>
			
			</fo:table-row></fo:table-body>
		</fo:table>
		
		<fo:table width="490pt" margin-top="40pt" table-layout="fixed" keep-with-next.within-page="always">
			<fo:table-column column-width="490pt"/>
			<fo:table-body> <fo:table-row> <fo:table-cell padding-top="5pt" padding-after="5pt" >
				<fo:block text-align="center">
					 Girl Horoscope
				</fo:block>
			</fo:table-cell></fo:table-row></fo:table-body>
		</fo:table>
		
		<fo:table width="490pt" margin-top="10pt" table-layout="fixed">
			<fo:table-column column-width="245pt"/>
			<fo:table-column column-width="245pt"/>
			<fo:table-body> <fo:table-row> 
				<fo:table-cell padding-top="5pt" padding-after="5pt"  >
					<fo:block margin-top="20pt" >
						
						<xsl:apply-templates select="Girl/Chart[@Name='Rasi']" /> 

					</fo:block>
				</fo:table-cell>
			
				<fo:table-cell padding-top="5pt" padding-after="5pt"  >
					<fo:block margin-top="20pt" >
						
						<xsl:apply-templates select="Girl/Chart[@Name='Navamsa']" /> 

					</fo:block>
			</fo:table-cell>
			
			</fo:table-row></fo:table-body>
		</fo:table>
	
	</xsl:template>

</xsl:stylesheet>

