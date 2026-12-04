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
		<fo:table-column column-width="34pt"/>
		<fo:table-column column-width="82pt"/>
		<fo:table-column column-width="43pt"/>
		<fo:table-column column-width="67pt"/>
		<fo:table-column column-width="58pt"/>
		<fo:table-column column-width="44pt"/>
		<fo:table-column column-width="37pt"/>
		<fo:table-column column-width="47pt"/>
		<fo:table-column column-width="51pt"/>
		<fo:table-column column-width="37pt"/>

		<fo:table-header> <fo:table-row >

			<xsl:for-each select="Planet-Position[1]/*[self::Planet or self::Longitude or self::Rasi or self::NakshathraPada or self::JaiminiKaraka or self::Retrograde or self::Combust or self::Dignity or self::Functional-Status or self::Aspects]" >

				<fo:table-cell padding-left="2.5pt" padding-right="2pt" padding-top="4pt" padding-bottom="4pt" border-color="lightgray" border-after-style="groove" border-right-style="solid">
					<fo:block font-size="7.5pt" font-family="sans-serif" font-weight="700">
						<xsl:value-of select="name()" />
					</fo:block>
				</fo:table-cell>

			</xsl:for-each>

		</fo:table-row></fo:table-header>
		
		<fo:table-body >

			<xsl:for-each select="Planet-Position" >

				<fo:table-row >
					<xsl:for-each select="*[self::Planet or self::Longitude or self::Rasi or self::NakshathraPada or self::JaiminiKaraka or self::Retrograde or self::Combust or self::Dignity or self::Functional-Status or self::Aspects]" >
						<fo:table-cell padding-left="2.5pt" padding-right="2pt" padding-top="4pt" padding-bottom="4pt" border-color="lightgray" border-right-style="solid" border-after-style="solid" >
							<fo:block font-size="7.5pt" font-family="sans-serif">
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
