<?xml version='1.0'?>
<xsl:stylesheet version="1.1" xmlns:xsl="http://www.w3.org/1999/XSL/Transform" 
xmlns:fo="http://www.w3.org/1999/XSL/Format" xmlns:java="java" exclude-result-prefixes="fo">	


	<xsl:template match="Varga-Chart">
	
		<fo:block span="all" font-weight="700" font-size="12pt" text-align="center" space-before="10pt" space-after="10pt" keep-with-next.within-page="always">
			Varga Charts
		</fo:block>
		
		<fo:block keep-together.within-column="always" space-before="10pt" space-after="10pt" >

			<xsl:apply-templates select="Chart[@Name='Bhava']" />

		</fo:block>

		<fo:block keep-together.within-column="always" space-before="10pt" space-after="10pt" >

			<xsl:apply-templates select="Chart[@Name='Hora']" />

		</fo:block>
			

		<fo:block keep-together.within-column="always" space-before="10pt" space-after="10pt" >

			<xsl:apply-templates select="Chart[@Name='Chaturtamsa']" />

		</fo:block>

		<fo:block keep-together.within-column="always" space-before="10pt" space-after="10pt" >

			<xsl:apply-templates select="Chart[@Name='Rasi']" />

		</fo:block>

		<fo:block keep-together.within-column="always" space-before="10pt" space-after="10pt" >

			<xsl:apply-templates select="Chart[@Name='Drekkana']" />

		</fo:block>

		<fo:block keep-together.within-column="always" space-before="10pt" space-after="10pt" >

			<xsl:apply-templates select="Chart[@Name='Navamsa']" />

		</fo:block>

		<fo:block keep-together.within-column="always" space-before="10pt" space-after="10pt" >

			<xsl:apply-templates select="Chart[@Name='Saptamsa']" />

		</fo:block>

		<fo:block keep-together.within-column="always" space-before="10pt" space-after="10pt" >

			<xsl:apply-templates select="Chart[@Name='Dwadasamsa']" />

		</fo:block>

		<fo:block keep-together.within-column="always" space-before="10pt" space-after="10pt" >

			<xsl:apply-templates select="Chart[@Name='Vimshamsa']" />

		</fo:block>

		<fo:block keep-together.within-column="always" space-before="10pt" space-after="10pt" >

			<xsl:apply-templates select="Chart[@Name='Dasamsa']" />

		</fo:block>

		<fo:block keep-together.within-column="always" space-before="10pt" space-after="10pt" >

			<xsl:apply-templates select="Chart[@Name='Shodasamsa']" />

		</fo:block>

		<fo:block keep-together.within-column="always" space-before="10pt" space-after="10pt" >

			<xsl:apply-templates select="Chart[@Name='ChaturVimshamsa']" />

		</fo:block>

		<fo:block keep-together.within-column="always" space-before="10pt" space-after="10pt" >

			<xsl:apply-templates select="Chart[@Name='Bhamsa']" />

		</fo:block>

		<fo:block keep-together.within-column="always" space-before="10pt" space-after="10pt" >

			<xsl:apply-templates select="Chart[@Name='Khavedamsa']" />

		</fo:block>

		<fo:block keep-together.within-column="always" space-before="10pt" space-after="10pt" >

			<xsl:apply-templates select="Chart[@Name='Shastiamsa']" />

		</fo:block>

		<fo:block keep-together.within-column="always" space-before="10pt" space-after="10pt" >

			<xsl:apply-templates select="Chart[@Name='Trimshamsa']" />

		</fo:block>

		<fo:block keep-together.within-column="always" space-before="10pt" space-after="10pt" >

			<xsl:apply-templates select="Chart[@Name='Akshvedamsa']" />

		</fo:block>

		<fo:block keep-together.within-column="always" space-before="10pt" space-after="10pt" >

			<xsl:apply-templates select="Chart[@Name='Panchamsa']" />

		</fo:block>

		<fo:block keep-together.within-column="always" space-before="10pt" space-after="10pt" >

			<xsl:apply-templates select="Chart[@Name='Shashtamsa']" />

		</fo:block>

		<fo:block keep-together.within-column="always" space-before="10pt" space-after="10pt" >

			<xsl:apply-templates select="Chart[@Name='Ashtamsa']" />

		</fo:block>

		<fo:block keep-together.within-column="always" space-before="10pt" space-after="10pt" >

			<xsl:apply-templates select="Chart[@Name='Ekadamsa']" />

		</fo:block>
	
	</xsl:template>

</xsl:stylesheet>