<?xml version='1.0'?>
<xsl:stylesheet version="1.1" xmlns:xsl="http://www.w3.org/1999/XSL/Transform" 
xmlns:fo="http://www.w3.org/1999/XSL/Format"  exclude-result-prefixes="fo">	


<xsl:template match="Planetary-Position">
	
	<fo:table width="500pt" margin-top="40" table-layout="fixed">
		<fo:table-body> <fo:table-row> <fo:table-cell padding-top="5" padding-after="5" >
			<fo:block text-align="center" >
				 Planetary Position
			</fo:block>
		</fo:table-cell></fo:table-row></fo:table-body>
	</fo:table>

	<fo:table width="500pt" margin-top="10" table-layout="fixed" border-color="lightgray" border-left-style="solid" border-top-style="solid">

		<fo:table-header> <fo:table-row height="17pt" >

			<xsl:for-each select="Planet-Position[1]/*[self::Planet or self::Longitude or self::Rasi or self::NakshathraPada or self::JaiminiKaraka or self::Retrograde or self::Combust or self::Dignity or self::Functional-Status or self::Aspects]" >

				<xsl:call-template name="table-header-row" />

			</xsl:for-each>

		</fo:table-row></fo:table-header>
		
		<fo:table-body >

			<xsl:for-each select="Planet-Position" >

				<fo:table-row height="15pt" >
					<xsl:for-each select="*[self::Planet or self::Longitude or self::Rasi or self::NakshathraPada or self::JaiminiKaraka or self::Retrograde or self::Combust or self::Dignity or self::Functional-Status or self::Aspects]" >
						<fo:table-cell padding-left="5pt" padding-top="5pt" border-color="lightgray" border-right-style="solid" border-after-style="solid" >
							<fo:block font-size="10pt" font-family="Tahoma">
								<xsl:value-of select="." />
							</fo:block>
						</fo:table-cell>
					</xsl:for-each>
				</fo:table-row>

			</xsl:for-each>
		</fo:table-body>
	</fo:table>

</xsl:template>

</xsl:stylesheet>