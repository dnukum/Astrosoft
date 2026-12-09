<?xml version='1.0'?>
<xsl:stylesheet version="1.1" xmlns:xsl="http://www.w3.org/1999/XSL/Transform" 
xmlns:fo="http://www.w3.org/1999/XSL/Format" exclude-result-prefixes="fo">	


	<xsl:template match="Bhava-Positions">
		
		<fo:table width="490pt" margin-top="40pt" table-layout="fixed" keep-with-next.within-page="always">
			<fo:table-column column-width="490pt"/>
			<fo:table-body> <fo:table-row> <fo:table-cell padding-top="5pt" padding-after="5pt" >
				<fo:block text-align="center">
					 Bhava Position
				</fo:block>
			</fo:table-cell></fo:table-row></fo:table-body>
		</fo:table>
	
		<fo:table width="490pt" margin-top="10pt" table-layout="fixed" border-color="lightgray" border-left-style="solid" border-top-style="solid">
			<fo:table-column column-width="50pt"/>
			<fo:table-column column-width="85pt"/>
			<fo:table-column column-width="90pt"/>
			<fo:table-column column-width="90pt"/>
			<fo:table-column column-width="90pt"/>
			<fo:table-column column-width="85pt"/>
	
			<fo:table-header> <fo:table-row >
	
				<xsl:for-each select="Bhava-Position[1]/child::node()" >
	
					<xsl:call-template name="table-header-row" />
	
				</xsl:for-each>
	
			</fo:table-row></fo:table-header>
			
			<fo:table-body >
	
				<xsl:for-each select="Bhava-Position" >
	
					<xsl:call-template name="table-row" />
	
				</xsl:for-each>
			</fo:table-body>
		</fo:table>
	
	</xsl:template>

</xsl:stylesheet>